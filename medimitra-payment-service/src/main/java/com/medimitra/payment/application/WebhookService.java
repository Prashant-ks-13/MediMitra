package com.medimitra.payment.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.payment.application.port.ProcessedWebhookRepository;
import com.medimitra.payment.application.port.VerifiedWebhookEvent;
import com.medimitra.payment.domain.ProviderType;
import java.util.Map;

/**
 * Backs {@code POST /payments/webhooks/{provider}}. Verifies the signature first (so a forged
 * request never even reaches the dedupe table), then relies on
 * {@link ProcessedWebhookRepository#tryMarkProcessed} as the real dedupe guard before touching
 * {@link PaymentService} at all (README section 10.3 point 7).
 */
public class WebhookService {

    private final WebhookVerifierRegistry verifiers;
    private final ProcessedWebhookRepository processedWebhooks;
    private final PaymentService paymentService;
    private final ClockProvider clockProvider;

    public WebhookService(
            WebhookVerifierRegistry verifiers, ProcessedWebhookRepository processedWebhooks, PaymentService paymentService,
            ClockProvider clockProvider) {
        this.verifiers = verifiers;
        this.processedWebhooks = processedWebhooks;
        this.paymentService = paymentService;
        this.clockProvider = clockProvider;
    }

    public void handle(ProviderType provider, String rawBody, Map<String, String> headers) {
        VerifiedWebhookEvent event = verifiers.forProvider(provider).verify(rawBody, headers);
        boolean firstDelivery = processedWebhooks.tryMarkProcessed(provider, event.providerEventId(), clockProvider.now());
        if (!firstDelivery) {
            return;
        }
        paymentService.applyProviderEvent(event);
    }
}
