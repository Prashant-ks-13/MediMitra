package com.medimitra.providerdirectory.application.port;

import com.medimitra.providerdirectory.domain.Clinic;
import java.util.Optional;
import java.util.UUID;

public interface ClinicRepository {

    Optional<Clinic> findById(UUID id);

    void save(Clinic clinic);
}
