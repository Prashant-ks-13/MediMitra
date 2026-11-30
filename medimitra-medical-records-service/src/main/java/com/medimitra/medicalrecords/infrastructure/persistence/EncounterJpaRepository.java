package com.medimitra.medicalrecords.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaEncounterRepository} should talk to Spring Data directly. */
interface EncounterJpaRepository extends JpaRepository<EncounterJpaEntity, UUID> {
    List<EncounterJpaEntity> findByPatientId(UUID patientId);
}
