package com.medimitra.consentaccess.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaConsentRepository} should talk to Spring Data directly. */
interface ConsentJpaRepository extends JpaRepository<ConsentJpaEntity, UUID> {
    List<ConsentJpaEntity> findByPatientId(UUID patientId);
}
