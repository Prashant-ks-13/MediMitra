package com.medimitra.bookingsaga.application.port;

import com.medimitra.bookingsaga.domain.BookingSaga;
import java.util.Optional;
import java.util.UUID;

public interface SagaRepository {

    Optional<BookingSaga> findByAppointmentId(UUID appointmentId);

    void save(BookingSaga saga);
}
