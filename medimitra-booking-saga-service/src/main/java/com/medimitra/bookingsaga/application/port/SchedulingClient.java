package com.medimitra.bookingsaga.application.port;

import java.util.UUID;

/** Calls Scheduling's own public API — never its database (same note as {@link PaymentClient}). */
public interface SchedulingClient {

    /** @throws ConfirmRejectedException if Scheduling rejects the confirmation (see its Javadoc). Any other exception is transient. */
    void confirm(UUID appointmentId, UUID paymentId);

    /** README section 9's {@code payment.failed} handling: "release the held slot" immediately, not after the hold-TTL window. */
    void releaseForPaymentFailure(UUID appointmentId, String reason);
}
