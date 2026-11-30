package com.medimitra.payment.application.port;

import java.util.Objects;

public record RefundResult(ProviderRefundRef providerRef, ProviderRefundStatus status) {

    public RefundResult {
        Objects.requireNonNull(providerRef, "providerRef");
        Objects.requireNonNull(status, "status");
    }
}
