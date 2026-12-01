package com.medimitra.payment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Region;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.RefundProcessor;
import com.medimitra.payment.domain.PaymentMethod;
import com.medimitra.payment.domain.ProviderType;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PaymentProcessorFactoryTest {

    @Test
    void forContextReturnsAResilientWrapperAroundTheRoutedProvider() {
        PaymentProcessor razorpay = mock(PaymentProcessor.class);
        when(razorpay.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentProcessor stripe = mock(PaymentProcessor.class);
        when(stripe.provider()).thenReturn(ProviderType.STRIPE);
        PaymentProcessorFactory factory = new PaymentProcessorFactory(
                List.of(razorpay, stripe), new PaymentRoutingConfig(Map.of(Region.IN, ProviderType.RAZORPAY, Region.US, ProviderType.STRIPE)));

        PaymentProcessor resolved = factory.forContext(Region.IN, PaymentMethod.UPI);

        assertEquals(ProviderType.RAZORPAY, resolved.provider());
        assertEquals(ResilientPaymentProcessor.class, resolved.getClass());
    }

    @Test
    void forContextRejectsARegionWithNoRoutingEntry() {
        PaymentProcessor razorpay = mock(PaymentProcessor.class);
        when(razorpay.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(razorpay), new PaymentRoutingConfig(Map.of(Region.IN, ProviderType.RAZORPAY)));

        assertThrows(IllegalStateException.class, () -> factory.forContext(Region.EU, PaymentMethod.CARD));
    }

    @Test
    void forContextRejectsARoutedProviderWithNoRegisteredBean() {
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(), new PaymentRoutingConfig(Map.of(Region.IN, ProviderType.RAZORPAY)));

        assertThrows(IllegalStateException.class, () -> factory.forContext(Region.IN, PaymentMethod.UPI));
    }

    @Test
    void processorForReturnsAResilientWrapperAroundThatProviderDirectly() {
        PaymentProcessor razorpay = mock(PaymentProcessor.class);
        when(razorpay.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(razorpay), new PaymentRoutingConfig(Map.of()));

        PaymentProcessor resolved = factory.processorFor(ProviderType.RAZORPAY);

        assertEquals(ProviderType.RAZORPAY, resolved.provider());
        assertEquals(ResilientPaymentProcessor.class, resolved.getClass());
    }

    @Test
    void processorForRejectsAProviderWithNoRegisteredBean() {
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(), new PaymentRoutingConfig(Map.of()));

        assertThrows(IllegalStateException.class, () -> factory.processorFor(ProviderType.RAZORPAY));
    }

    @Test
    void refundProcessorForReturnsTheUnwrappedAdapterForThatProvider() {
        PaymentProcessor razorpay = mock(
                PaymentProcessor.class, org.mockito.Mockito.withSettings().extraInterfaces(RefundProcessor.class));
        when(razorpay.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(razorpay), new PaymentRoutingConfig(Map.of()));

        assertEquals(razorpay, factory.refundProcessorFor(ProviderType.RAZORPAY));
    }

    @Test
    void refundProcessorForRejectsAProviderWithNoRegisteredBean() {
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(), new PaymentRoutingConfig(Map.of()));

        assertThrows(IllegalStateException.class, () -> factory.refundProcessorFor(ProviderType.RAZORPAY));
    }

    @Test
    void refundProcessorForRejectsAProviderThatDoesNotImplementRefundProcessor() {
        PaymentProcessor razorpay = mock(PaymentProcessor.class);
        when(razorpay.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(razorpay), new PaymentRoutingConfig(Map.of()));

        assertThrows(IllegalStateException.class, () -> factory.refundProcessorFor(ProviderType.RAZORPAY));
    }
}
