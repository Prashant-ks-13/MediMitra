package com.medimitra.medicalrecords.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaObservationRepository} should talk to Spring Data directly. */
interface ObservationJpaRepository extends JpaRepository<ObservationJpaEntity, UUID> {
    List<ObservationJpaEntity> findByPatientId(UUID patientId);

    List<ObservationJpaEntity> findByPatientIdAndTestCode(UUID patientId, String testCode);
}
