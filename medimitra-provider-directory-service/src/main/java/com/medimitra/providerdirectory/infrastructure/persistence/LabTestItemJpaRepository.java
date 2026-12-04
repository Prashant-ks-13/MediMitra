package com.medimitra.providerdirectory.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaLabTestItemRepository} in this same package may use it directly. */
interface LabTestItemJpaRepository extends JpaRepository<LabTestItemJpaEntity, UUID> {

    boolean existsByLabIdAndCode(UUID labId, String code);

    Optional<LabTestItemJpaEntity> findByLabIdAndCodeAndType(UUID labId, String code, String type);

    List<LabTestItemJpaEntity> findAllByLabId(UUID labId);
}
