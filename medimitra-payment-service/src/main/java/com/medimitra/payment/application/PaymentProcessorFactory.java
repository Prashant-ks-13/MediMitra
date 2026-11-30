package com.medimitra.payment.application;

import com.medimitra.common.core.Region;
import com.medimitra.payment.application.port.PaymentProcessor;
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
        ProviderType type = routing.providerFor(region, method);
        PaymentProcessor processor = processors.get(type);
        if (processor == null) {
            throw new IllegalStateException("no PaymentProcessor bean registered for provider " + type);
        }
        return new ResilientPaymentProcessor(processor);
    }
}
