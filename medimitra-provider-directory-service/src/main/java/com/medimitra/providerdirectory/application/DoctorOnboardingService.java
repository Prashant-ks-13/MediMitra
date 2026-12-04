package com.medimitra.providerdirectory.application;

import com.medimitra.common.contracts.event.UserRegisteredV1;
import com.medimitra.common.contracts.event.UserRole;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.providerdirectory.application.port.DoctorRepository;
import com.medimitra.providerdirectory.domain.Doctor;
import java.time.Instant;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Consumes {@code user.registered} and creates the bare {@link Doctor} record — same pattern as Patient Profile's {@code PatientCreationService}. */
public class DoctorOnboardingService {

    private final DoctorRepository repository;
    private final ClockProvider clockProvider;

    public DoctorOnboardingService(DoctorRepository repository, ClockProvider clockProvider) {
        this.repository = repository;
        this.clockProvider = clockProvider;
    }

    /** Only {@code DOCTOR} registrations get a Doctor row. */
    @Transactional
    public void createFromRegistration(UserRegisteredV1 event) {
        if (event.role() != UserRole.DOCTOR) {
            return;
        }
        UUID userId = event.userId().value();
        if (repository.existsById(userId)) {
            return;
        }
        Instant now = clockProvider.now();
        repository.save(Doctor.pending(userId, event.region(), now));
    }
}
