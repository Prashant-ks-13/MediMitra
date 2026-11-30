package com.medimitra.payment.application;

import com.medimitra.common.core.exception.ExternalServiceUnavailableException;
import com.medimitra.common.core.exception.PaymentProviderException;
import com.medimitra.payment.PaymentErrorCodes;
import com.medimitra.payment.application.port.PaymentIntentRequest;
import com.medimitra.payment.application.port.PaymentIntentResult;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.ProviderPaymentRef;
import com.medimitra.payment.application.port.ProviderPaymentStatus;
import com.medimitra.payment.domain.ProviderType;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.time.Duration;
import java.util.function.Supplier;

/**
 * README section 10.2's Decorator: wraps any {@link PaymentProcessor} with a circuit breaker and
 * retry, so a flaky or down provider fails fast instead of hanging every caller. Only
 * {@link PaymentProcessor} is wrapped here, matching the factory snippet in the README exactly —
 * refund and webhook calls go straight to the adapter.
 */
public class ResilientPaymentProcessor implements PaymentProcessor {

    private final PaymentProcessor delegate;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public ResilientPaymentProcessor(PaymentProcessor delegate) {
        this.delegate = delegate;
        this.circuitBreaker = CircuitBreaker.of(
                "payment-processor-" + delegate.provider(),
                CircuitBreakerConfig
                        .custom()
                        .failureRateThreshold(50)
                        .slidingWindowSize(10)
                        .minimumNumberOfCalls(10)
                        .waitDurationInOpenState(Duration.ofSeconds(30))
                        .build());
        this.retry = Retry.of(
                "payment-processor-" + delegate.provider(),
                RetryConfig.custom().maxAttempts(3).waitDuration(Duration.ofMillis(200)).build());
    }

    @Override
    public PaymentIntentResult createIntent(PaymentIntentRequest request) {
        return callResiliently(() -> delegate.createIntent(request));
    }

    @Override
    public ProviderPaymentStatus fetchStatus(ProviderPaymentRef ref) {
        return callResiliently(() -> delegate.fetchStatus(ref));
    }

    @Override
    public ProviderType provider() {
        return delegate.provider();
    }

    private <T> T callResiliently(Supplier<T> call) {
        Supplier<T> decorated = Retry.decorateSupplier(retry, CircuitBreaker.decorateSupplier(circuitBreaker, call));
        try {
            return decorated.get();
        } catch (CallNotPermittedException e) {
            throw new ExternalServiceUnavailableException(
                    PaymentErrorCodes.PROVIDER_UNAVAILABLE, provider() + " circuit breaker is open", e);
        } catch (RuntimeException e) {
            throw new PaymentProviderException(PaymentErrorCodes.PROVIDER_CALL_FAILED, "call to " + provider() + " failed", e);
        }
    }
}
