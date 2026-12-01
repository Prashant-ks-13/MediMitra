package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.ProviderType;
import java.util.Map;
import java.util.Objects;

/**
 * A provider webhook whose signature has already been checked. {@code status} is each adapter's
 * own normalization of its provider's webhook vocabulary into the same common enum
 * {@link PaymentProcessor#fetchStatus} uses, so {@code WebhookService}/{@code PaymentService}
 * never branch on a provider-specific string. {@code payload} carries the raw parsed notification
 * for anything else a future branch (ledger, reconciliation) needs, kept generic since each
 * provider's shape differs.
 */
public record VerifiedWebhookEvent(
        ProviderType provider,
        String providerEventId,
        String eventType,
        String providerPaymentId,
        ProviderPaymentStatus status,
        long amountMinor,
        Map<String, Object> payload) {

    public VerifiedWebhookEvent {
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(providerEventId, "providerEventId");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(providerPaymentId, "providerPaymentId");
        Objects.requireNonNull(status, "status");
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
}
