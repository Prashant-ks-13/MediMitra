package com.medimitra.providerdirectory.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.contracts.event.ProviderVerifiedV1;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.providerdirectory.application.port.DoctorRepository;
import com.medimitra.providerdirectory.application.port.LicenceVerificationPort;
import com.medimitra.providerdirectory.domain.Doctor;
import com.medimitra.providerdirectory.domain.VerificationStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plain unit test of the business logic only — {@code @PreAuthorize} never fires on a directly-{@code new}-ed instance. */
class DoctorVerificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");
    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private DoctorVerificationService service(DoctorRepository repository, LicenceVerificationPort licenceVerificationPort, EventPublisher eventPublisher) {
        return new DoctorVerificationService(repository, licenceVerificationPort, eventPublisher, clockProvider, new RandomIdGenerator());
    }

    @Test
    void verifyMarksVerifiedAndPublishesProviderVerifiedWhenLicenceIsValid() {
        UUID doctorId = UUID.randomUUID();
        Doctor pending = Doctor
                .pending(doctorId, Region.IN, NOW.minusSeconds(60))
                .withProfile("LIC-1", java.util.Set.of(), java.util.Set.of(), java.util.Set.of(), null, NOW.minusSeconds(30));
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.findById(doctorId)).thenReturn(Optional.of(pending));
        LicenceVerificationPort licenceVerificationPort = mock(LicenceVerificationPort.class);
        when(licenceVerificationPort.isValid("LIC-1", Region.IN)).thenReturn(true);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        DoctorVerificationService service = service(repository, licenceVerificationPort, eventPublisher);

        Doctor verified = service.verify(doctorId);

        assertEquals(VerificationStatus.VERIFIED, verified.status());
        verify(eventPublisher).publish(org.mockito.ArgumentMatchers.argThat(
                (EventEnvelope<?> e) -> e.payload() instanceof ProviderVerifiedV1 payload && payload.providerId().equals(doctorId)));
    }

    @Test
    void verifyRejectsWhenLicenceIsInvalid() {
        UUID doctorId = UUID.randomUUID();
        Doctor pending = Doctor.pending(doctorId, Region.IN, NOW.minusSeconds(60));
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.findById(doctorId)).thenReturn(Optional.of(pending));
        LicenceVerificationPort licenceVerificationPort = mock(LicenceVerificationPort.class);
        when(licenceVerificationPort.isValid(any(), any())).thenReturn(false);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        DoctorVerificationService service = service(repository, licenceVerificationPort, eventPublisher);

        Doctor rejected = service.verify(doctorId);

        assertEquals(VerificationStatus.REJECTED, rejected.status());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void verifyRejectsWhenTheDoctorIsNotPending() {
        UUID doctorId = UUID.randomUUID();
        Doctor verified = Doctor.pending(doctorId, Region.IN, NOW.minusSeconds(60)).verify(NOW.minusSeconds(30));
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.findById(doctorId)).thenReturn(Optional.of(verified));
        DoctorVerificationService service = service(repository, mock(LicenceVerificationPort.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.verify(doctorId));
    }

    @Test
    void verifyRejectsWhenNoSuchDoctorExists() {
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.findById(any())).thenReturn(Optional.empty());
        DoctorVerificationService service = service(repository, mock(LicenceVerificationPort.class), mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.verify(UUID.randomUUID()));
    }

    @Test
    void rejectMarksRejectedWithTheGivenReason() {
        UUID doctorId = UUID.randomUUID();
        Doctor pending = Doctor.pending(doctorId, Region.IN, NOW.minusSeconds(60));
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.findById(doctorId)).thenReturn(Optional.of(pending));
        DoctorVerificationService service = service(repository, mock(LicenceVerificationPort.class), mock(EventPublisher.class));

        Doctor rejected = service.reject(doctorId, "incomplete documents");

        assertEquals(VerificationStatus.REJECTED, rejected.status());
        assertEquals("incomplete documents", rejected.rejectionReason());
    }
}
