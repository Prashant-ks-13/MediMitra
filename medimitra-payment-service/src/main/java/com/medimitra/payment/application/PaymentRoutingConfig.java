package com.medimitra.payment.application;

import com.medimitra.common.core.Region;
import com.medimitra.payment.domain.PaymentMethod;
import com.medimitra.payment.domain.ProviderType;
import java.util.Map;
import java.util.Objects;

/**
 * README section 10.2: "region + method -&gt; provider, from config". {@code method} isn't used to
 * pick the provider yet — one provider per region is enough for the three regions this platform
 * runs in — but the parameter stays in the signature so routing can grow per-method without
 * touching {@link PaymentProcessorFactory}'s callers.
 */
public record PaymentRoutingConfig(Map<Region, ProviderType> byRegion) {

    public PaymentRoutingConfig {
        Objects.requireNonNull(byRegion, "byRegion");
        byRegion = Map.copyOf(byRegion);
    }

    public ProviderType providerFor(Region region, PaymentMethod method) {
        ProviderType provider = byRegion.get(region);
        if (provider == null) {
            throw new IllegalStateException("no payment provider configured for region " + region);
        }
        return provider;
    }
}
