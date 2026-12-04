package com.medimitra.providerdirectory.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.providerdirectory.application.port.DoctorRepository;
import com.medimitra.providerdirectory.domain.Doctor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DoctorProfileServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");
    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void completeProfileFillsInTheDetailsWhenTheCallerIsTheDoctor() {
        UUID doctorId = UUID.randomUUID();
        Doctor pending = Doctor.pending(doctorId, Region.IN, NOW.minusSeconds(60));
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.findById(doctorId)).thenReturn(Optional.of(pending));
        DoctorProfileService service = new DoctorProfileService(repository, clockProvider);

        Doctor updated =
                service.completeProfile(doctorId, doctorId, "LIC-1", Set.of("CARDIOLOGY"), Set.of(), Set.of("en"), new Money(50000, "INR"));

        assertEquals("LIC-1", updated.licenceNumber());
        assertEquals(new Money(50000, "INR"), updated.consultationFee());
    }

    @Test
    void completeProfileRejectsWhenTheCallerIsNotTheDoctor() {
        UUID doctorId = UUID.randomUUID();
        Doctor pending = Doctor.pending(doctorId, Region.IN, NOW.minusSeconds(60));
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.findById(doctorId)).thenReturn(Optional.of(pending));
        DoctorProfileService service = new DoctorProfileService(repository, clockProvider);

        assertThrows(
                ConsentRequiredException.class,
                () -> service.completeProfile(doctorId, UUID.randomUUID(), "LIC-1", Set.of(), Set.of(), Set.of(), null));
    }

    @Test
    void getProfileRejectsWhenNoSuchDoctorExists() {
        DoctorRepository repository = mock(DoctorRepository.class);
        when(repository.findById(org.mockito.ArgumentMatchers.any())).thenReturn(Optional.empty());
        DoctorProfileService service = new DoctorProfileService(repository, clockProvider);

        assertThrows(ResourceNotFoundException.class, () -> service.getProfile(UUID.randomUUID()));
    }
}
