package com.medimitra.providerdirectory.application;

import com.medimitra.common.contracts.event.ProviderType;
import com.medimitra.common.contracts.event.ProviderVerifiedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.providerdirectory.ProviderDirectoryErrorCodes;
import com.medimitra.providerdirectory.application.port.DoctorRepository;
import com.medimitra.providerdirectory.application.port.LicenceVerificationPort;
import com.medimitra.providerdirectory.domain.Doctor;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs the {@code ADMIN}-only {@code POST /doctors/{id}/verify}/{@code .../reject} (README
 * section 11.8's {@code ProviderOnboardingService.verify(ProviderId, UserId admin)}) — the first
 * use of Spring Security's role-based {@code @PreAuthorize} in this codebase, which
 * {@code AuthenticatedPrincipal} was specifically built to support (its own Javadoc: "hasRole works
 * exactly as with any other Spring Security principal").
 */
public class DoctorVerificationService {

    private final DoctorRepository repository;
    private final LicenceVerificationPort licenceVerificationPort;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public DoctorVerificationService(
            DoctorRepository repository,
            LicenceVerificationPort licenceVerificationPort,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator) {
        this.repository = repository;
        this.licenceVerificationPort = licenceVerificationPort;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    /** If the licence check fails, the doctor is rejected rather than left stuck {@code PENDING} — the admin's action always resolves to an outcome. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Doctor verify(UUID doctorId) {
        Doctor doctor = requirePending(doctorId);
        Instant now = clockProvider.now();
        if (!licenceVerificationPort.isValid(doctor.licenceNumber(), doctor.region())) {
            Doctor rejected = doctor.reject("licence verification failed", now);
            repository.save(rejected);
            return rejected;
        }
        Doctor verified = doctor.verify(now);
        repository.save(verified);
        eventPublisher.publish(EventEnvelope.<ProviderVerifiedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("verified")
                .aggregateType("provider")
                .aggregateId(doctorId.toString())
                .region(verified.region())
                .occurredAt(now)
                .producer("provider-directory")
                .payload(new ProviderVerifiedV1(doctorId, ProviderType.DOCTOR, verified.region(), now))
                .build());
        return verified;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Doctor reject(UUID doctorId, String reason) {
        Doctor doctor = requirePending(doctorId);
        Doctor rejected = doctor.reject(reason, clockProvider.now());
        repository.save(rejected);
        return rejected;
    }

    private Doctor requirePending(UUID doctorId) {
        Doctor doctor = repository
                .findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException(ProviderDirectoryErrorCodes.DOCTOR_NOT_FOUND, "no doctor " + doctorId));
        if (!doctor.isPending()) {
            throw new InvalidStateTransitionException(
                    ProviderDirectoryErrorCodes.NOT_PENDING_VERIFICATION, "doctor " + doctorId + " is not pending verification");
        }
        return doctor;
    }
}
