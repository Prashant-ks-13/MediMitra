package com.medimitra.providerdirectory.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.providerdirectory.application.port.LabRepository;
import com.medimitra.providerdirectory.application.port.LabTestItemRepository;
import com.medimitra.providerdirectory.domain.Lab;
import com.medimitra.providerdirectory.domain.LabPanel;
import com.medimitra.providerdirectory.domain.LabTest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plain unit test of the business logic only — {@code @PreAuthorize} never fires on a directly-{@code new}-ed instance. */
class LabTestItemServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private Lab lab(UUID id) {
        return Lab.create(id, "Metropolis Labs", "Mumbai", null, "NABL", true, null, NOW);
    }

    @Test
    void addTestSavesALabTest() {
        UUID labId = UUID.randomUUID();
        LabRepository labRepository = mock(LabRepository.class);
        when(labRepository.findById(labId)).thenReturn(Optional.of(lab(labId)));
        LabTestItemRepository repository = mock(LabTestItemRepository.class);
        LabTestItemService service = new LabTestItemService(labRepository, repository);

        LabTest test = service.addTest(labId, "CBC", "Complete Blood Count", 5000, "INR");

        assertEquals("CBC", test.code());
        assertEquals(new Money(5000, "INR"), test.amount());
    }

    @Test
    void addTestRejectsWhenNoSuchLabExists() {
        LabRepository labRepository = mock(LabRepository.class);
        when(labRepository.findById(any())).thenReturn(Optional.empty());
        LabTestItemService service = new LabTestItemService(labRepository, mock(LabTestItemRepository.class));

        assertThrows(ResourceNotFoundException.class, () -> service.addTest(UUID.randomUUID(), "CBC", "name", 1, "INR"));
    }

    @Test
    void addTestRejectsADuplicateCode() {
        UUID labId = UUID.randomUUID();
        LabRepository labRepository = mock(LabRepository.class);
        when(labRepository.findById(labId)).thenReturn(Optional.of(lab(labId)));
        LabTestItemRepository repository = mock(LabTestItemRepository.class);
        when(repository.existsByLabIdAndCode(labId, "CBC")).thenReturn(true);
        LabTestItemService service = new LabTestItemService(labRepository, repository);

        assertThrows(ConflictException.class, () -> service.addTest(labId, "CBC", "name", 1, "INR"));
    }

    @Test
    void addPanelResolvesItsTestCodesAndSaves() {
        UUID labId = UUID.randomUUID();
        LabRepository labRepository = mock(LabRepository.class);
        when(labRepository.findById(labId)).thenReturn(Optional.of(lab(labId)));
        LabTestItemRepository repository = mock(LabTestItemRepository.class);
        LabTest cbc = new LabTest(labId, "CBC", "Complete Blood Count", new Money(5000, "INR"));
        when(repository.findTestByLabIdAndCode(labId, "CBC")).thenReturn(Optional.of(cbc));
        LabTestItemService service = new LabTestItemService(labRepository, repository);

        LabPanel panel = service.addPanel(labId, "BASIC", "Basic Panel", List.of("CBC"), 500, "INR");

        assertEquals(List.of(cbc), panel.tests());
        assertEquals(new Money(500, "INR"), panel.discount());
    }

    @Test
    void addPanelRejectsAnUnknownTestCode() {
        UUID labId = UUID.randomUUID();
        LabRepository labRepository = mock(LabRepository.class);
        when(labRepository.findById(labId)).thenReturn(Optional.of(lab(labId)));
        LabTestItemRepository repository = mock(LabTestItemRepository.class);
        when(repository.findTestByLabIdAndCode(labId, "MISSING")).thenReturn(Optional.empty());
        LabTestItemService service = new LabTestItemService(labRepository, repository);

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.addPanel(labId, "BASIC", "Basic Panel", List.of("MISSING"), 0, "INR"));
    }
}
