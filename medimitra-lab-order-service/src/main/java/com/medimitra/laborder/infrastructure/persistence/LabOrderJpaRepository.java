package com.medimitra.laborder.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaLabOrderRepository} in this same package may use it directly. */
interface LabOrderJpaRepository extends JpaRepository<LabOrderJpaEntity, UUID> {
}
