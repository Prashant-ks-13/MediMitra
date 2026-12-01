package com.medimitra.payment.application;

import com.medimitra.payment.application.port.WebhookVerifier;
import com.medimitra.payment.domain.ProviderType;
import java.util.Map;

/** README section 11.11's {@code WebhookVerifierRegistry} — looks up the right verifier for the provider a webhook claims to be from. */
public class WebhookVerifierRegistry {

    private final Map<ProviderType, WebhookVerifier> verifiers;

    public WebhookVerifierRegistry(Map<ProviderType, WebhookVerifier> verifiers) {
        this.verifiers = Map.copyOf(verifiers);
    }

    public WebhookVerifier forProvider(ProviderType provider) {
        WebhookVerifier verifier = verifiers.get(provider);
        if (verifier == null) {
            throw new IllegalStateException("no WebhookVerifier registered for provider " + provider);
        }
        return verifier;
    }
}
