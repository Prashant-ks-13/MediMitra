package com.medimitra.bookingsaga.application.port;

import com.medimitra.bookingsaga.domain.BookingType;
import com.medimitra.common.core.Money;
import java.util.UUID;

/**
 * Calls Payment's own public API ({@code POST /payments}, {@code POST /payments/{id}/refund}) —
 * never its database — matching the Mediator pattern's intent (README section 11.11's note: this
 * service "talks to Scheduling, Lab Order and Payment exclusively through their own public APIs").
 */
public interface PaymentClient {

    /** {@code method} is a placeholder (README section 10.5 pricing decision) until a real checkout/method-selection flow exists. */
    UUID createPayment(BookingType bookingType, UUID bookingReferenceId, Money amount, String method);

    /** Always a full, automatic refund (README section 10.7's {@code SystemErrorPolicy}) — {@code reasonRef} is the idempotency key for retries. */
    void refundFull(UUID paymentId, String reasonRef);

    /** {@code GET /payments/{id}}, coarsened to {@link PaymentOutcome} — used only by {@code SagaRecoveryJob} to resume a stuck saga. */
    PaymentOutcome fetchStatus(UUID paymentId);
}
