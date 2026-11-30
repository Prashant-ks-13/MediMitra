package com.medimitra.medicalrecords.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaRecordVersionRepository} should talk to Spring Data directly. */
interface RecordVersionJpaRepository extends JpaRepository<RecordVersionJpaEntity, UUID> {
}
