package com.medimitra.providerdirectory.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.contracts.event.UserRegisteredV1;
import com.medimitra.common.contracts.event.UserRole;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.UserId;
import com.medimitra.providerdirectory.application.port.DoctorRepository;
import com.medimitra.providerdirectory.domain.VerificationStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DoctorOnboardingServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");
    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createsAPendingDoctorForADoctorRegistration() {
        UUID userId = UUID.randomUUID();
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.existsById(userId)).thenReturn(false);
        DoctorOnboardingService service = new DoctorOnboardingService(repository, clockProvider);

        service.createFromRegistration(new UserRegisteredV1(UserId.of(userId), UserRole.DOCTOR, Region.IN, NOW));

        verify(repository).save(argThat(doctor -> doctor.id().equals(userId) && doctor.status() == VerificationStatus.PENDING));
    }

    @Test
    void ignoresAPatientRegistration() {
        DoctorRepository repository = mock(DoctorRepository.class);
        DoctorOnboardingService service = new DoctorOnboardingService(repository, clockProvider);

        service.createFromRegistration(new UserRegisteredV1(UserId.of(UUID.randomUUID()), UserRole.PATIENT, Region.IN, NOW));

        verify(repository, never()).save(any());
    }

    @Test
    void isIdempotentWhenTheDoctorAlreadyExists() {
        UUID userId = UUID.randomUUID();
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.existsById(userId)).thenReturn(true);
        DoctorOnboardingService service = new DoctorOnboardingService(repository, clockProvider);

        service.createFromRegistration(new UserRegisteredV1(UserId.of(userId), UserRole.DOCTOR, Region.IN, NOW));

        verify(repository, never()).save(any());
    }
}
