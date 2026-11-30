package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.ProviderType;
import java.util.Objects;

public record ProviderRefundRef(ProviderType provider, String providerRefundId) {

    public ProviderRefundRef {
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(providerRefundId, "providerRefundId");
    }
}
