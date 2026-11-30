package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.ProviderType;
import java.util.Map;
import java.util.Objects;

/**
 * A provider webhook whose signature has already been checked — {@code payload} carries whatever
 * fields {@code WebhookService} (built in the webhook-processing branch) needs to act on it, kept
 * generic here since each provider's raw notification shape differs.
 */
public record VerifiedWebhookEvent(
        ProviderType provider, String providerEventId, String eventType, String providerPaymentId, Map<String, Object> payload) {

    public VerifiedWebhookEvent {
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(providerEventId, "providerEventId");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(providerPaymentId, "providerPaymentId");
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
}
