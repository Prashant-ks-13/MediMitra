package com.medimitra.bookingsaga.application.port;

import com.medimitra.bookingsaga.domain.BookingSaga;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SagaRepository {

    Optional<BookingSaga> findByBookingReferenceId(UUID bookingReferenceId);

    void save(BookingSaga saga);

    /** README section 10.6's "Orchestrator crashes mid-saga" — sagas still {@code PAYMENT_CREATED} past {@code olderThan}, for {@code SagaRecoveryJob}. */
    List<BookingSaga> findStuckPaymentCreated(Instant olderThan);
}
