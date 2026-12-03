package com.medimitra.bookingsaga.domain;

/**
 * README section 10.5's saga outcomes. There is no separate "started, payment not yet created"
 * state — {@link BookingSaga} is only ever persisted once {@code PaymentClient.createPayment} has
 * already returned a real {@code paymentId}, since that call is synchronous.
 */
public enum SagaStatus {
    PAYMENT_CREATED,
    CONFIRMED,
    FAILED
}
