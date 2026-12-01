package com.medimitra.common.security;

import java.util.UUID;

/**
 * Port to Payment's {@code GET /payments/{id}} (README section 6) — used synchronously before
 * confirming anything money-gated (e.g. Scheduling's {@code BookingService.confirm}), never
 * trusted away in favour of the "any valid token" pattern every other service-to-service call
 * here uses: a real financial confirmation requires a real, verified capture, not just an
 * authenticated caller.
 */
public interface PaymentVerificationClient {

    /** Whether {@code paymentId} is actually {@code CAPTURED} and tied to {@code bookingReferenceId} — never guessed on a timeout or error, always {@code false}. */
    boolean isCaptured(UUID paymentId, UUID bookingReferenceId);
}
