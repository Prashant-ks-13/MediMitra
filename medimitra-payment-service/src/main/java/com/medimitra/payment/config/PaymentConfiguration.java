package com.medimitra.payment.config;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.payment.application.LedgerService;
import com.medimitra.payment.application.PaymentProcessorFactory;
import com.medimitra.payment.application.PaymentRoutingConfig;
import com.medimitra.payment.application.PaymentService;
import com.medimitra.payment.application.ReconciliationJob;
import com.medimitra.payment.application.RefundService;
import com.medimitra.payment.application.WebhookService;
import com.medimitra.payment.application.WebhookVerifierRegistry;
import com.medimitra.payment.application.port.LedgerRepository;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.ProcessedWebhookRepository;
import com.medimitra.payment.application.port.RefundRepository;
import com.medimitra.payment.application.port.WebhookVerifier;
import com.medimitra.payment.domain.NoShowPolicy;
import com.medimitra.payment.domain.ProviderCancelledPolicy;
import com.medimitra.payment.domain.ProviderType;
import com.medimitra.payment.domain.RefundPolicyResolver;
import com.medimitra.payment.domain.RefundReason;
import com.medimitra.payment.domain.SystemErrorPolicy;
import com.medimitra.payment.domain.TieredCancellationPolicy;
import com.medimitra.payment.infrastructure.provider.adyen.AdyenAdapter;
import com.medimitra.payment.infrastructure.provider.razorpay.RazorpayAdapter;
import com.medimitra.payment.infrastructure.provider.stripe.StripeAdapter;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** {@code PaymentRepository} itself is not wired here — its JPA adapter is {@code @Repository}-annotated and self-registering (see its Javadoc). */
@Configuration
@EnableConfigurationProperties({
        PaymentRoutingProperties.class, RazorpayProperties.class, StripeProperties.class, AdyenProperties.class,
        ReconciliationProperties.class})
public class PaymentConfiguration {

    @Bean
    public RazorpayAdapter razorpayAdapter(RestClient.Builder restClientBuilder, RazorpayProperties properties) {
        return new RazorpayAdapter(
                restClientBuilder, properties.getBaseUrl(), properties.getKeyId(), properties.getKeySecret(),
                properties.getWebhookSecret());
    }

    @Bean
    public StripeAdapter stripeAdapter(RestClient.Builder restClientBuilder, StripeProperties properties) {
        return new StripeAdapter(restClientBuilder, properties.getBaseUrl(), properties.getSecretKey(), properties.getWebhookSecret());
    }

    @Bean
    public AdyenAdapter adyenAdapter(RestClient.Builder restClientBuilder, AdyenProperties properties) {
        return new AdyenAdapter(
                restClientBuilder, properties.getBaseUrl(), properties.getApiKey(), properties.getMerchantAccount(),
                properties.getHmacKey());
    }

    @Bean
    public PaymentRoutingConfig paymentRoutingConfig(PaymentRoutingProperties properties) {
        Map<Region, ProviderType> byRegion = properties
                .getByRegion()
                .entrySet()
                .stream()
                .collect(Collectors.toMap(e -> Region.valueOf(e.getKey()), e -> ProviderType.valueOf(e.getValue())));
        return new PaymentRoutingConfig(byRegion);
    }

    @Bean
    public PaymentProcessorFactory paymentProcessorFactory(
            RazorpayAdapter razorpayAdapter, StripeAdapter stripeAdapter, AdyenAdapter adyenAdapter, PaymentRoutingConfig routing) {
        List<PaymentProcessor> processors = List.of(razorpayAdapter, stripeAdapter, adyenAdapter);
        return new PaymentProcessorFactory(processors, routing);
    }

    @Bean
    public LedgerService ledgerService(LedgerRepository repository, ClockProvider clockProvider, IdGenerator idGenerator) {
        return new LedgerService(repository, clockProvider, idGenerator);
    }

    @Bean
    public PaymentService paymentService(
            PaymentRepository repository, PaymentProcessorFactory factory, LedgerService ledgerService, EventPublisher eventPublisher,
            ClockProvider clockProvider, IdGenerator idGenerator) {
        return new PaymentService(repository, factory, ledgerService, eventPublisher, clockProvider, idGenerator);
    }

    @Bean
    public WebhookVerifierRegistry webhookVerifierRegistry(RazorpayAdapter razorpayAdapter, StripeAdapter stripeAdapter, AdyenAdapter adyenAdapter) {
        Map<ProviderType, WebhookVerifier> verifiers = Map.of(
                ProviderType.RAZORPAY, razorpayAdapter, ProviderType.STRIPE, stripeAdapter, ProviderType.ADYEN, adyenAdapter);
        return new WebhookVerifierRegistry(verifiers);
    }

    @Bean
    public WebhookService webhookService(
            WebhookVerifierRegistry verifiers, ProcessedWebhookRepository processedWebhooks, PaymentService paymentService,
            ClockProvider clockProvider) {
        return new WebhookService(verifiers, processedWebhooks, paymentService, clockProvider);
    }

    @Bean
    public RefundPolicyResolver refundPolicyResolver() {
        return new RefundPolicyResolver(Map.of(
                RefundReason.PROVIDER_CANCELLED, new ProviderCancelledPolicy(), RefundReason.PATIENT_CANCELLED,
                new TieredCancellationPolicy(), RefundReason.NO_SHOW, new NoShowPolicy(), RefundReason.SYSTEM_ERROR,
                new SystemErrorPolicy()));
    }

    @Bean
    public RefundService refundService(
            RefundRepository refunds, PaymentRepository payments, RefundPolicyResolver policies, PaymentProcessorFactory factory,
            LedgerService ledgerService, EventPublisher eventPublisher, ClockProvider clockProvider, IdGenerator idGenerator) {
        return new RefundService(refunds, payments, policies, factory, ledgerService, eventPublisher, clockProvider, idGenerator);
    }

    @Bean
    public ReconciliationJob reconciliationJob(
            PaymentRepository payments, RefundRepository refunds, PaymentService paymentService, RefundService refundService,
            ClockProvider clockProvider, ReconciliationProperties properties) {
        return new ReconciliationJob(
                payments, refunds, paymentService, refundService, clockProvider,
                Duration.ofMinutes(properties.getStaleThresholdMinutes()));
    }
}
