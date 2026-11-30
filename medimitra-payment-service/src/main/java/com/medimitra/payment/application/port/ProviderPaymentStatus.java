package com.medimitra.payment.application.port;

/** Each adapter normalizes its own provider's status vocabulary into this — PaymentService never branches on provider-specific strings. */
public enum ProviderPaymentStatus {
    CREATED,
    PENDING,
    SUCCEEDED,
    FAILED
}
