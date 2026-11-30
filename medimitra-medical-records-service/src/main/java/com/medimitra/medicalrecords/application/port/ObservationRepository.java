package com.medimitra.medicalrecords.application.port;

import com.medimitra.medicalrecords.domain.Observation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface ObservationRepository {
    Optional<Observation> findById(UUID id);

    List<Observation> findByPatientId(UUID patientId);

    List<Observation> findByPatientIdAndTestCode(UUID patientId, String testCode);

    void save(Observation observation);
}
