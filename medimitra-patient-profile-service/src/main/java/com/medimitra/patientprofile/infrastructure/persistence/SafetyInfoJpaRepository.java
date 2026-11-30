package com.medimitra.patientprofile.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaSafetyInfoRepository} should talk to Spring Data directly. */
interface SafetyInfoJpaRepository extends JpaRepository<SafetyInfoJpaEntity, UUID> {
}
