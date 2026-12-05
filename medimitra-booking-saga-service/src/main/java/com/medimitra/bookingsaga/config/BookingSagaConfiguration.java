package com.medimitra.bookingsaga.config;

import com.medimitra.bookingsaga.application.BookingSagaOrchestrator;
import com.medimitra.bookingsaga.application.SagaRecoveryJob;
import com.medimitra.bookingsaga.application.port.LabOrderClient;
import com.medimitra.bookingsaga.application.port.PaymentClient;
import com.medimitra.bookingsaga.application.port.ProviderDirectoryClient;
import com.medimitra.bookingsaga.application.port.SagaRepository;
import com.medimitra.bookingsaga.application.port.SchedulingClient;
import com.medimitra.bookingsaga.infrastructure.client.RestLabOrderClient;
import com.medimitra.bookingsaga.infrastructure.client.RestPaymentClient;
import com.medimitra.bookingsaga.infrastructure.client.RestProviderDirectoryClient;
import com.medimitra.bookingsaga.infrastructure.client.RestSchedulingClient;
import com.medimitra.bookingsaga.infrastructure.messaging.AppointmentBookedConsumer;
import com.medimitra.bookingsaga.infrastructure.messaging.AppointmentBookedKafkaListener;
import com.medimitra.bookingsaga.infrastructure.messaging.LabOrderBookedConsumer;
import com.medimitra.bookingsaga.infrastructure.messaging.LabOrderBookedKafkaListener;
import com.medimitra.bookingsaga.infrastructure.messaging.PaymentFailedConsumer;
import com.medimitra.bookingsaga.infrastructure.messaging.PaymentFailedKafkaListener;
import com.medimitra.bookingsaga.infrastructure.messaging.PaymentSucceededConsumer;
import com.medimitra.bookingsaga.infrastructure.messaging.PaymentSucceededKafkaListener;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Money;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.common.security.ServiceTokenProvider;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** {@code SagaRepository} itself is not wired here — its JPA adapter is {@code @Repository}-annotated and self-registering (see its Javadoc). */
@Configuration
@EnableConfigurationProperties(BookingSagaProperties.class)
public class BookingSagaConfiguration {

    @Bean
    public PaymentClient paymentClient(RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, BookingSagaProperties properties) {
        BookingSagaProperties.Payment config = properties.getPayment();
        return new RestPaymentClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    public SchedulingClient schedulingClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, BookingSagaProperties properties) {
        BookingSagaProperties.Scheduling config = properties.getScheduling();
        return new RestSchedulingClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    public LabOrderClient labOrderClient(RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, BookingSagaProperties properties) {
        BookingSagaProperties.LabOrder config = properties.getLabOrder();
        return new RestLabOrderClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    public ProviderDirectoryClient providerDirectoryClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, BookingSagaProperties properties) {
        BookingSagaProperties.ProviderDirectory config = properties.getProviderDirectory();
        return new RestProviderDirectoryClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    public BookingSagaOrchestrator bookingSagaOrchestrator(
            SagaRepository sagaRepository,
            PaymentClient paymentClient,
            SchedulingClient schedulingClient,
            LabOrderClient labOrderClient,
            ProviderDirectoryClient providerDirectoryClient,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            BookingSagaProperties properties) {
        BookingSagaProperties.Pricing pricing = properties.getPricing();
        return new BookingSagaOrchestrator(
                sagaRepository, paymentClient, schedulingClient, labOrderClient, providerDirectoryClient, eventPublisher, clockProvider,
                idGenerator, new Money(pricing.getAmountMinor(), pricing.getCurrency()), pricing.getMethod());
    }

    @Bean
    public AppointmentBookedConsumer appointmentBookedConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, BookingSagaOrchestrator orchestrator) {
        return new AppointmentBookedConsumer(processedEventRepository, clockProvider, orchestrator);
    }

    @Bean
    public AppointmentBookedKafkaListener appointmentBookedKafkaListener(EventEnvelopeCodec codec, AppointmentBookedConsumer consumer) {
        return new AppointmentBookedKafkaListener(codec, consumer);
    }

    @Bean
    public LabOrderBookedConsumer labOrderBookedConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, BookingSagaOrchestrator orchestrator) {
        return new LabOrderBookedConsumer(processedEventRepository, clockProvider, orchestrator);
    }

    @Bean
    public LabOrderBookedKafkaListener labOrderBookedKafkaListener(EventEnvelopeCodec codec, LabOrderBookedConsumer consumer) {
        return new LabOrderBookedKafkaListener(codec, consumer);
    }

    @Bean
    public PaymentSucceededConsumer paymentSucceededConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, BookingSagaOrchestrator orchestrator) {
        return new PaymentSucceededConsumer(processedEventRepository, clockProvider, orchestrator);
    }

    @Bean
    public PaymentSucceededKafkaListener paymentSucceededKafkaListener(EventEnvelopeCodec codec, PaymentSucceededConsumer consumer) {
        return new PaymentSucceededKafkaListener(codec, consumer);
    }

    @Bean
    public PaymentFailedConsumer paymentFailedConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, BookingSagaOrchestrator orchestrator) {
        return new PaymentFailedConsumer(processedEventRepository, clockProvider, orchestrator);
    }

    @Bean
    public PaymentFailedKafkaListener paymentFailedKafkaListener(EventEnvelopeCodec codec, PaymentFailedConsumer consumer) {
        return new PaymentFailedKafkaListener(codec, consumer);
    }

    @Bean
    public SagaRecoveryJob sagaRecoveryJob(
            SagaRepository sagaRepository, BookingSagaOrchestrator orchestrator, ClockProvider clockProvider, BookingSagaProperties properties) {
        return new SagaRecoveryJob(
                sagaRepository, orchestrator, clockProvider, Duration.ofSeconds(properties.getRecovery().getStuckAfterSeconds()));
    }
}
