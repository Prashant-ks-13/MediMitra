package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.ProviderType;
import java.util.Objects;

/** Identifies a payment at the provider — opaque to everything except the adapter that issued it. */
public record ProviderPaymentRef(ProviderType provider, String providerPaymentId) {

    public ProviderPaymentRef {
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(providerPaymentId, "providerPaymentId");
    }
}
