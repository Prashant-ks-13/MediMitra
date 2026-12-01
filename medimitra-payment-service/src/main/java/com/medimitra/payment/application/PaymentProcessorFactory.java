package com.medimitra.payment.application;

import com.medimitra.common.core.Region;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.RefundProcessor;
import com.medimitra.payment.domain.PaymentMethod;
import com.medimitra.payment.domain.ProviderType;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** README section 10.2's Factory Method: callers ask for a capability by region/method, not a concrete provider. */
public class PaymentProcessorFactory {

    private final Map<ProviderType, PaymentProcessor> processors;
    private final PaymentRoutingConfig routing;

    public PaymentProcessorFactory(List<PaymentProcessor> processors, PaymentRoutingConfig routing) {
        this.processors = processors.stream().collect(Collectors.toMap(PaymentProcessor::provider, Function.identity()));
        this.routing = routing;
    }

    public PaymentProcessor forContext(Region region, PaymentMethod method) {
        return processorFor(routing.providerFor(region, method));
    }

    /** README section 10.9: {@code ReconciliationJob} already knows which provider a stuck payment is with — no need to re-resolve by region/method. */
    public PaymentProcessor processorFor(ProviderType provider) {
        PaymentProcessor processor = processors.get(provider);
        if (processor == null) {
            throw new IllegalStateException("no PaymentProcessor bean registered for provider " + provider);
        }
        return new ResilientPaymentProcessor(processor);
    }

    /**
     * README section 10.7: refunds always go back through the same provider the payment was
     * captured by — not re-resolved by region/method. Not wrapped in {@link ResilientPaymentProcessor}
     * — that decorator only implements {@link PaymentProcessor}, matching the README's own factory
     * snippet, which decorates payment-intent calls only.
     */
    public RefundProcessor refundProcessorFor(ProviderType provider) {
        PaymentProcessor processor = processors.get(provider);
        if (processor == null) {
            throw new IllegalStateException("no PaymentProcessor bean registered for provider " + provider);
        }
        if (!(processor instanceof RefundProcessor refundProcessor)) {
            throw new IllegalStateException("provider " + provider + " does not support refunds");
        }
        return refundProcessor;
    }
}
