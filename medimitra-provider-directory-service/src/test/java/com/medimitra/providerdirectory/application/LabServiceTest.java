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
import com.medimitra.providerdirectory.application.port.LabRepository;
import com.medimitra.providerdirectory.domain.Lab;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plain unit test of the business logic only — {@code @PreAuthorize} never fires on a directly-{@code new}-ed instance. */
class LabServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");
    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createLabSavesAndReturnsIt() {
        LabRepository repository = mock(LabRepository.class);
        LabService service = new LabService(repository, clockProvider, new RandomIdGenerator());

        Lab lab = service.createLab("Metropolis Labs", "Mumbai", "1 Lab Street", "NABL", true, "base64-encoded-public-key");

        assertEquals("Metropolis Labs", lab.name());
        assertEquals("Mumbai", lab.city());
        assertEquals("base64-encoded-public-key", lab.resultSigningKey());
        verify(repository).save(lab);
    }

    @Test
    void getLabRejectsWhenNoSuchLabExists() {
        LabRepository repository = mock(LabRepository.class);
        when(repository.findById(any())).thenReturn(Optional.empty());
        LabService service = new LabService(repository, clockProvider, new RandomIdGenerator());

        assertThrows(ResourceNotFoundException.class, () -> service.getLab(UUID.randomUUID()));
    }
}
