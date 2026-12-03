package com.medimitra.bookingsaga.application.port;

import java.util.UUID;

/**
 * Thrown by {@link SchedulingClient#confirm} when Scheduling rejects the confirmation (a 4xx —
 * {@code PAYMENT_NOT_VERIFIED} or {@code SLOT_TAKEN}), distinct from a transient network/5xx
 * failure: README section 10.5's "hold expired and slot taken" branch is a real business outcome
 * that must trigger compensation (refund + {@code booking.failed}), never a reason to just retry.
 */
public class ConfirmRejectedException extends RuntimeException {

    private final UUID appointmentId;
    private final UUID paymentId;

    public ConfirmRejectedException(UUID appointmentId, UUID paymentId, Throwable cause) {
        super("Scheduling rejected confirm for appointment " + appointmentId + ", payment " + paymentId, cause);
        this.appointmentId = appointmentId;
        this.paymentId = paymentId;
    }

    public UUID appointmentId() {
        return appointmentId;
    }

    public UUID paymentId() {
        return paymentId;
    }
}
