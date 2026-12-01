package com.medimitra.payment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.payment.application.port.LedgerRepository;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.ProcessedWebhookRepository;
import com.medimitra.payment.application.port.ProviderPaymentStatus;
import com.medimitra.payment.application.port.VerifiedWebhookEvent;
import com.medimitra.payment.application.port.WebhookVerifier;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.ProviderType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** {@link PaymentService} isn't mocked here — see Scheduling's {@code HoldExpiryJobTest} Javadoc for why; a real instance wired with mocked ports is used instead. */
class WebhookServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:10:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private PaymentService realPaymentService(PaymentRepository repository) {
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(processor), new PaymentRoutingConfig(Map.of(Region.IN, ProviderType.RAZORPAY)));
        LedgerService ledgerService = new LedgerService(mock(LedgerRepository.class), clockProvider, new RandomIdGenerator());
        return new PaymentService(repository, factory, ledgerService, mock(EventPublisher.class), clockProvider, new RandomIdGenerator());
    }

    @Test
    void handleVerifiesDedupesAndAppliesTheEvent() {
        String providerPaymentId = "pay_1";
        VerifiedWebhookEvent event = new VerifiedWebhookEvent(
                ProviderType.RAZORPAY, "evt-1", "payment.captured", providerPaymentId, ProviderPaymentStatus.SUCCEEDED, 50000, Map.of());
        WebhookVerifier verifier = mock(WebhookVerifier.class);
        when(verifier.verify("raw-body", Map.of("X-Razorpay-Signature", "sig"))).thenReturn(event);
        WebhookVerifierRegistry registry = new WebhookVerifierRegistry(Map.of(ProviderType.RAZORPAY, verifier));
        ProcessedWebhookRepository processedWebhooks = mock(ProcessedWebhookRepository.class);
        when(processedWebhooks.tryMarkProcessed(ProviderType.RAZORPAY, "evt-1", NOW)).thenReturn(true);
        Payment pending = Payment
                .create(UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                        ProviderType.RAZORPAY, Region.IN, NOW.minusSeconds(60))
                .markPending(providerPaymentId, NOW.minusSeconds(30));
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findByProviderAndProviderPaymentId(ProviderType.RAZORPAY, providerPaymentId)).thenReturn(Optional.of(pending));
        WebhookService service = new WebhookService(registry, processedWebhooks, realPaymentService(repository), clockProvider);

        service.handle(ProviderType.RAZORPAY, "raw-body", Map.of("X-Razorpay-Signature", "sig"));

        org.mockito.ArgumentCaptor<Payment> saved = org.mockito.ArgumentCaptor.forClass(Payment.class);
        verify(repository).save(saved.capture());
        assertEquals(com.medimitra.payment.domain.PaymentStatus.CAPTURED, saved.getValue().status());
    }

    @Test
    void handleSkipsProcessingOnADuplicateDelivery() {
        VerifiedWebhookEvent event = new VerifiedWebhookEvent(
                ProviderType.RAZORPAY, "evt-1", "payment.captured", "pay_1", ProviderPaymentStatus.SUCCEEDED, 50000, Map.of());
        WebhookVerifier verifier = mock(WebhookVerifier.class);
        when(verifier.verify(any(), any())).thenReturn(event);
        WebhookVerifierRegistry registry = new WebhookVerifierRegistry(Map.of(ProviderType.RAZORPAY, verifier));
        ProcessedWebhookRepository processedWebhooks = mock(ProcessedWebhookRepository.class);
        when(processedWebhooks.tryMarkProcessed(ProviderType.RAZORPAY, "evt-1", NOW)).thenReturn(false);
        PaymentRepository repository = mock(PaymentRepository.class);
        WebhookService service = new WebhookService(registry, processedWebhooks, realPaymentService(repository), clockProvider);

        service.handle(ProviderType.RAZORPAY, "raw-body", Map.of());

        verify(repository, never()).findByProviderAndProviderPaymentId(any(), any());
    }
}
