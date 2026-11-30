package com.medimitra.payment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.exception.ExternalServiceUnavailableException;
import com.medimitra.common.core.exception.PaymentProviderException;
import com.medimitra.payment.application.port.PaymentIntentRequest;
import com.medimitra.payment.application.port.PaymentIntentResult;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.ProviderPaymentRef;
import com.medimitra.payment.application.port.ProviderPaymentStatus;
import com.medimitra.payment.domain.PaymentMethod;
import com.medimitra.payment.domain.ProviderType;
import org.junit.jupiter.api.Test;

class ResilientPaymentProcessorTest {

    private static final PaymentIntentRequest REQUEST = new PaymentIntentRequest("idem-1", new Money(50000, "INR"), PaymentMethod.UPI, null);

    @Test
    void passesThroughASuccessfulCall() {
        PaymentProcessor delegate = mock(PaymentProcessor.class);
        when(delegate.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentIntentResult expected = new PaymentIntentResult(new ProviderPaymentRef(ProviderType.RAZORPAY, "order-1"), ProviderPaymentStatus.PENDING);
        when(delegate.createIntent(any())).thenReturn(expected);
        ResilientPaymentProcessor resilient = new ResilientPaymentProcessor(delegate);

        assertEquals(expected, resilient.createIntent(REQUEST));
        assertEquals(ProviderType.RAZORPAY, resilient.provider());
    }

    @Test
    void wrapsARepeatedFailureAsPaymentProviderExceptionBeforeTheBreakerOpens() {
        PaymentProcessor delegate = mock(PaymentProcessor.class);
        when(delegate.provider()).thenReturn(ProviderType.RAZORPAY);
        when(delegate.createIntent(any())).thenThrow(new RuntimeException("provider down"));
        ResilientPaymentProcessor resilient = new ResilientPaymentProcessor(delegate);

        assertThrows(PaymentProviderException.class, () -> resilient.createIntent(REQUEST));
    }

    @Test
    void opensTheCircuitBreakerAfterEnoughFailuresAndFailsFast() {
        PaymentProcessor delegate = mock(PaymentProcessor.class);
        when(delegate.provider()).thenReturn(ProviderType.RAZORPAY);
        when(delegate.createIntent(any())).thenThrow(new RuntimeException("provider down"));
        ResilientPaymentProcessor resilient = new ResilientPaymentProcessor(delegate);

        for (int i = 0; i < 10; i++) {
            try {
                resilient.createIntent(REQUEST);
                fail("expected an exception");
            } catch (ExternalServiceUnavailableException e) {
                assertTrue(true);
                return;
            } catch (PaymentProviderException expected) {
                // breaker still closed, keep accumulating failures
            }
        }
        fail("circuit breaker never opened after repeated failures");
    }
}
