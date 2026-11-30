package com.medimitra.scheduling.application.port;

import com.medimitra.scheduling.domain.AvailabilityTemplate;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface AvailabilityTemplateRepository {
    Optional<AvailabilityTemplate> findByDoctorId(UUID doctorId);

    void save(AvailabilityTemplate template);
}
