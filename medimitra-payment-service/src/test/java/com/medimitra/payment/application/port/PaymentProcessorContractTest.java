package com.medimitra.payment.application.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.medimitra.payment.domain.ProviderType;
import org.junit.jupiter.api.Test;

/**
 * README section 7/11.11: "a shared abstract contract test suite runs against every adapter."
 * Lives inside {@code medimitra-payment-service}'s own test tree, not {@code medimitra-common-test}
 * — {@link PaymentProcessor} and its request/response types are this service's own application-port
 * types, and a shared common module must never depend on a specific service's business types
 * (README section 7's own rule for why common modules hold only cross-cutting plumbing). Each
 * subclass points {@link #processor()} at an adapter wired against its own HTTP stub — this class
 * only checks behavior every adapter must share, not provider-specific response shapes.
 */
public abstract class PaymentProcessorContractTest {

    protected abstract PaymentProcessor processor();

    protected abstract PaymentIntentRequest validRequest();

    protected abstract ProviderType expectedProvider();

    @Test
    void reportsItsOwnProviderType() {
        assertEquals(expectedProvider(), processor().provider());
    }

    @Test
    void createIntentReturnsAUsableProviderReference() {
        PaymentIntentResult result = processor().createIntent(validRequest());

        assertEquals(expectedProvider(), result.providerRef().provider());
        assertFalse(result.providerRef().providerPaymentId().isBlank());
        assertNotNull(result.status());
    }

    @Test
    void fetchStatusResolvesTheReferenceJustCreated() {
        PaymentIntentResult created = processor().createIntent(validRequest());

        ProviderPaymentStatus status = processor().fetchStatus(created.providerRef());

        assertNotNull(status);
    }
}
