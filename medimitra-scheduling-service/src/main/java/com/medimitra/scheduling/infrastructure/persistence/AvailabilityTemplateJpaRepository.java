package com.medimitra.scheduling.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaAvailabilityTemplateRepository} should talk to Spring Data directly. */
interface AvailabilityTemplateJpaRepository extends JpaRepository<AvailabilityTemplateJpaEntity, UUID> {
}
