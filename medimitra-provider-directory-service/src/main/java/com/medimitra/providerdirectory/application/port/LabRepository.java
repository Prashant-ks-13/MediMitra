package com.medimitra.providerdirectory.application.port;

import com.medimitra.providerdirectory.domain.Lab;
import java.util.Optional;
import java.util.UUID;

public interface LabRepository {

    Optional<Lab> findById(UUID id);

    void save(Lab lab);
}
