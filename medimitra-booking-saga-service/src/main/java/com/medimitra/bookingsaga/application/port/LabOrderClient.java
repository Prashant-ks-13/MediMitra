package com.medimitra.bookingsaga.application.port;

import java.util.Optional;
import java.util.UUID;

/** Calls Lab Order's own public API — never its database (same note as {@link PaymentClient}). */
public interface LabOrderClient {

    /** @throws ConfirmRejectedException if Lab Order rejects the confirmation (see its Javadoc). Any other exception is transient. */
    void confirm(UUID labOrderId, UUID paymentId);

    /** README section 9's {@code payment.failed} handling: cancel the lab order immediately, mirroring Scheduling's held-slot release. */
    void releaseForPaymentFailure(UUID labOrderId, String reason);

    /** Empty only if the lab order isn't found — {@link com.medimitra.bookingsaga.application.BookingSagaOrchestrator} falls back to its own placeholder amount/method in that case. */
    Optional<LabOrderBookingDetails> findBookingDetails(UUID labOrderId);
}
