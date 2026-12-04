package com.medimitra.providerdirectory.application.port;

import com.medimitra.providerdirectory.domain.LabTest;
import com.medimitra.providerdirectory.domain.LabTestItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LabTestItemRepository {

    boolean existsByLabIdAndCode(UUID labId, String code);

    /** Only ever resolves to a {@link LabTest} — used to validate/resolve the codes a new {@code LabPanel} references. */
    Optional<LabTest> findTestByLabIdAndCode(UUID labId, String code);

    List<LabTestItem> findAllByLabId(UUID labId);

    void save(LabTestItem item);
}
