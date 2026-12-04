package com.medimitra.providerdirectory.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.providerdirectory.application.port.ClinicRepository;
import com.medimitra.providerdirectory.domain.Clinic;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plain unit test of the business logic only — {@code @PreAuthorize} never fires on a directly-{@code new}-ed instance. */
class ClinicServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");
    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createClinicSavesAndReturnsIt() {
        ClinicRepository repository = mock(ClinicRepository.class);
        ClinicService service = new ClinicService(repository, clockProvider, new RandomIdGenerator());

        Clinic clinic = service.createClinic("Apollo", "Chennai", "123 Main St");

        assertEquals("Apollo", clinic.name());
        assertEquals("Chennai", clinic.city());
        verify(repository).save(clinic);
    }

    @Test
    void getClinicRejectsWhenNoSuchClinicExists() {
        ClinicRepository repository = mock(ClinicRepository.class);
        when(repository.findById(any())).thenReturn(Optional.empty());
        ClinicService service = new ClinicService(repository, clockProvider, new RandomIdGenerator());

        assertThrows(ResourceNotFoundException.class, () -> service.getClinic(UUID.randomUUID()));
    }
}
