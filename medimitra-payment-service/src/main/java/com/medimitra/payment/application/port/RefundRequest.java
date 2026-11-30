package com.medimitra.payment.application.port;

import com.medimitra.common.core.Money;
import java.util.Objects;

/** {@code idempotencyKey} is our own {@code refund.id} — README section 10.7: the provider call is idempotent on it. */
public record RefundRequest(String idempotencyKey, String providerPaymentId, Money amount) {

    public RefundRequest {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(providerPaymentId, "providerPaymentId");
        Objects.requireNonNull(amount, "amount");
    }
}
