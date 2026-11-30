package com.medimitra.scheduling.application.port;

import com.medimitra.scheduling.domain.Appointment;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface AppointmentRepository {
    Optional<Appointment> findById(UUID id);

    void save(Appointment appointment);
}
