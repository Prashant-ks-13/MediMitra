package com.medimitra.payment.application.port;

import java.util.Objects;

public record PaymentIntentResult(ProviderPaymentRef providerRef, ProviderPaymentStatus status) {

    public PaymentIntentResult {
        Objects.requireNonNull(providerRef, "providerRef");
        Objects.requireNonNull(status, "status");
    }
}
