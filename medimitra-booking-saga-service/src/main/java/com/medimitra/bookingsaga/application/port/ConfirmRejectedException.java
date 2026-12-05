package com.medimitra.bookingsaga.application.port;

import java.util.UUID;

/**
 * Thrown by {@link SchedulingClient#confirm}/{@link LabOrderClient#confirm} when the booking
 * service rejects the confirmation (a 4xx — {@code PAYMENT_NOT_VERIFIED}, {@code SLOT_TAKEN} or
 * {@code NOT_BOOKED}), distinct from a transient network/5xx failure: README section 10.5's "hold
 * expired and slot taken" branch is a real business outcome that must trigger compensation
 * (refund + {@code booking.failed}), never a reason to just retry.
 */
public class ConfirmRejectedException extends RuntimeException {

    private final UUID bookingReferenceId;
    private final UUID paymentId;

    public ConfirmRejectedException(UUID bookingReferenceId, UUID paymentId, Throwable cause) {
        super("confirmation rejected for booking " + bookingReferenceId + ", payment " + paymentId, cause);
        this.bookingReferenceId = bookingReferenceId;
        this.paymentId = paymentId;
    }

    public UUID bookingReferenceId() {
        return bookingReferenceId;
    }

    public UUID paymentId() {
        return paymentId;
    }
}
