package com.medimitra.payment.application;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.medimitra.payment.application.port.WebhookVerifier;
import com.medimitra.payment.domain.ProviderType;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WebhookVerifierRegistryTest {

    @Test
    void forProviderReturnsTheRegisteredVerifier() {
        WebhookVerifier razorpayVerifier = mock(WebhookVerifier.class);
        WebhookVerifierRegistry registry = new WebhookVerifierRegistry(Map.of(ProviderType.RAZORPAY, razorpayVerifier));

        assertSame(razorpayVerifier, registry.forProvider(ProviderType.RAZORPAY));
    }

    @Test
    void forProviderRejectsAnUnregisteredProvider() {
        WebhookVerifierRegistry registry = new WebhookVerifierRegistry(Map.of(ProviderType.RAZORPAY, mock(WebhookVerifier.class)));

        assertThrows(IllegalStateException.class, () -> registry.forProvider(ProviderType.STRIPE));
    }
}
