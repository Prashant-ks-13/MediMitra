package com.medimitra.providerdirectory.application;

import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.core.Money;
import com.medimitra.providerdirectory.ProviderDirectoryErrorCodes;
import com.medimitra.providerdirectory.application.port.LabRepository;
import com.medimitra.providerdirectory.application.port.LabTestItemRepository;
import com.medimitra.providerdirectory.domain.LabPanel;
import com.medimitra.providerdirectory.domain.LabTest;
import com.medimitra.providerdirectory.domain.LabTestItem;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

/** Backs {@code POST /lab-tests}/{@code .../panels} ({@code ADMIN}-only) and {@code GET /lab-tests?labId=}. */
public class LabTestItemService {

    private final LabRepository labRepository;
    private final LabTestItemRepository repository;

    public LabTestItemService(LabRepository labRepository, LabTestItemRepository repository) {
        this.labRepository = labRepository;
        this.repository = repository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public LabTest addTest(UUID labId, String code, String name, long amountMinor, String currency) {
        requireLabExists(labId);
        requireCodeNotTaken(labId, code);
        LabTest test = new LabTest(labId, code, name, new Money(amountMinor, currency));
        repository.save(test);
        return test;
    }

    /** {@code testCodes} must each already exist as a plain {@code LabTest} in the same lab's catalogue — see {@link LabPanel}'s Javadoc on why panels can't nest. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public LabPanel addPanel(UUID labId, String code, String name, List<String> testCodes, long discountMinor, String currency) {
        requireLabExists(labId);
        requireCodeNotTaken(labId, code);
        List<LabTest> tests = testCodes
                .stream()
                .map(testCode -> repository
                        .findTestByLabIdAndCode(labId, testCode)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                ProviderDirectoryErrorCodes.UNKNOWN_TEST_CODE, "no test " + testCode + " in lab " + labId + "'s catalogue")))
                .toList();
        LabPanel panel = new LabPanel(labId, code, name, tests, new Money(discountMinor, currency));
        repository.save(panel);
        return panel;
    }

    public List<LabTestItem> listForLab(UUID labId) {
        requireLabExists(labId);
        return repository.findAllByLabId(labId);
    }

    private void requireLabExists(UUID labId) {
        if (labRepository.findById(labId).isEmpty()) {
            throw new ResourceNotFoundException(ProviderDirectoryErrorCodes.LAB_NOT_FOUND, "no lab " + labId);
        }
    }

    private void requireCodeNotTaken(UUID labId, String code) {
        if (repository.existsByLabIdAndCode(labId, code)) {
            throw new ConflictException(ProviderDirectoryErrorCodes.DUPLICATE_TEST_CODE, "lab " + labId + " already has an item with code " + code);
        }
    }
}
