package com.medimitra.medicalrecords.application.port;

import com.medimitra.medicalrecords.domain.Encounter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface EncounterRepository {
    Optional<Encounter> findById(UUID id);

    List<Encounter> findByPatientId(UUID patientId);

    void save(Encounter encounter);
}
