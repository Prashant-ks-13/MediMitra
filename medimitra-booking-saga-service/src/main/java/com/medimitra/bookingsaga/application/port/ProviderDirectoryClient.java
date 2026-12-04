package com.medimitra.bookingsaga.application.port;

import com.medimitra.common.core.Money;
import java.util.Optional;
import java.util.UUID;

/**
 * Calls Provider Directory's own public API ({@code GET /doctors/{id}}) — never its database
 * (same note as {@link PaymentClient}/{@link SchedulingClient}).
 */
public interface ProviderDirectoryClient {

    /** Empty when the doctor hasn't set a consultation fee yet (or doesn't exist) — {@link com.medimitra.bookingsaga.application.BookingSagaOrchestrator} falls back to its own placeholder price in that case. */
    Optional<Money> findConsultationFee(UUID doctorId);
}
