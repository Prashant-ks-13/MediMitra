package com.medimitra.bookingsaga.application.port;

import java.util.Optional;
import java.util.UUID;

/** Calls Scheduling's own public API — never its database (same note as {@link PaymentClient}). */
public interface SchedulingClient {

    /** @throws ConfirmRejectedException if Scheduling rejects the confirmation (see its Javadoc). Any other exception is transient. */
    void confirm(UUID appointmentId, UUID paymentId);

    /** README section 9's {@code payment.failed} handling: "release the held slot" immediately, not after the hold-TTL window. */
    void releaseForPaymentFailure(UUID appointmentId, String reason);

    /** Empty when the patient didn't express a preference (or the appointment isn't found) — {@link com.medimitra.bookingsaga.application.BookingSagaOrchestrator} falls back to its own placeholder method in that case. */
    Optional<String> findPreferredMethod(UUID appointmentId);
}
