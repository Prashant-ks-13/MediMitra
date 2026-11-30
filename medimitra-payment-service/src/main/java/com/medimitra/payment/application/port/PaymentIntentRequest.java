package com.medimitra.payment.application.port;

import com.medimitra.common.core.Money;
import com.medimitra.payment.domain.PaymentMethod;
import java.util.Objects;

/** {@code idempotencyKey} is our own {@code payment.id} — README section 10.3 point 5: the provider call is idempotent on it. */
public record PaymentIntentRequest(String idempotencyKey, Money amount, PaymentMethod method, String description) {

    public PaymentIntentRequest {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(method, "method");
    }
}
