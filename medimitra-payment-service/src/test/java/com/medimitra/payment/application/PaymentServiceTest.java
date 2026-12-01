package com.medimitra.payment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.contracts.event.PaymentFailedV1;
import com.medimitra.common.contracts.event.PaymentSucceededV1;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.payment.application.port.LedgerRepository;
import com.medimitra.payment.application.port.PaymentIntentRequest;
import com.medimitra.payment.application.port.PaymentIntentResult;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.ProviderPaymentRef;
import com.medimitra.payment.application.port.ProviderPaymentStatus;
import com.medimitra.payment.application.port.VerifiedWebhookEvent;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.PaymentMethod;
import com.medimitra.payment.domain.PaymentStatus;
import com.medimitra.payment.domain.ProviderType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plain unit test — {@code PaymentProcessorFactory} is given a fake single-processor factory so no real HTTP/resilience4j wiring is needed here. */
class PaymentServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private PaymentProcessorFactory factoryReturning(PaymentProcessor processor) {
        return new PaymentProcessorFactory(
                java.util.List.of(processor), new PaymentRoutingConfig(java.util.Map.of(Region.IN, processor.provider())));
    }

    /** {@link LedgerService} isn't mocked — see Scheduling's {@code HoldExpiryJobTest} Javadoc for why; a real instance wired with a mocked repository is used instead. */
    private LedgerService ledgerService() {
        return new LedgerService(mock(LedgerRepository.class), clockProvider, new RandomIdGenerator());
    }

    private PaymentService service(PaymentRepository repository, PaymentProcessor processor, EventPublisher eventPublisher) {
        return new PaymentService(repository, factoryReturning(processor), ledgerService(), eventPublisher, clockProvider, new RandomIdGenerator());
    }

    @Test
    void createPaymentCallsTheProcessorAndSavesAPendingPayment() {
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        UUID providerPaymentId = UUID.randomUUID();
        when(processor.createIntent(any())).thenReturn(
                new PaymentIntentResult(new ProviderPaymentRef(ProviderType.RAZORPAY, providerPaymentId.toString()), ProviderPaymentStatus.PENDING));
        PaymentRepository repository = mock(PaymentRepository.class);
        PaymentService service = service(repository, processor, mock(EventPublisher.class));
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());
        Money amount = new Money(50000, "INR");

        Payment payment = service.createPayment(booking, amount, Region.IN, PaymentMethod.UPI);

        assertEquals(PaymentStatus.PENDING, payment.status());
        assertEquals(providerPaymentId.toString(), payment.providerPaymentId());
        assertEquals(booking, payment.booking());
        verify(repository).save(payment);
    }

    @Test
    void createPaymentRejectsWhenALivePaymentAlreadyExistsForTheBooking() {
        PaymentRepository repository = mock(PaymentRepository.class);
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());
        when(repository.existsActiveForBooking(booking.type(), booking.id())).thenReturn(true);
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentService service = service(repository, processor, mock(EventPublisher.class));

        assertThrows(
                ConflictException.class,
                () -> service.createPayment(booking, new Money(50000, "INR"), Region.IN, PaymentMethod.UPI));
        verify(processor, never()).createIntent(any(PaymentIntentRequest.class));
    }

    @Test
    void createPaymentDoesNotPersistAnythingWhenTheProviderCallFails() {
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        when(processor.createIntent(any())).thenThrow(new RuntimeException("provider down"));
        PaymentRepository repository = mock(PaymentRepository.class);
        PaymentService service = service(repository, processor, mock(EventPublisher.class));
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());

        assertThrows(RuntimeException.class, () -> service.createPayment(booking, new Money(50000, "INR"), Region.IN, PaymentMethod.UPI));

        verify(repository, never()).save(any());
    }

    @Test
    void getPaymentReturnsTheStoredPayment() {
        UUID id = UUID.randomUUID();
        Payment payment = Payment.create(id, new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                ProviderType.RAZORPAY, Region.IN, NOW);
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(payment));
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentService service = service(repository, processor, mock(EventPublisher.class));

        assertEquals(payment, service.getPayment(id));
    }

    @Test
    void getPaymentRejectsWhenNoSuchPaymentExists() {
        UUID id = UUID.randomUUID();
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findById(id)).thenReturn(Optional.empty());
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentService service = service(repository, processor, mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.getPayment(id));
    }

    private Payment pendingPayment(UUID providerPaymentId) {
        return Payment
                .create(UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                        ProviderType.RAZORPAY, Region.IN, NOW.minusSeconds(60))
                .markPending(providerPaymentId.toString(), NOW.minusSeconds(30));
    }

    @Test
    void applyProviderEventCapturesOnSucceededAndPublishesPaymentSucceeded() {
        UUID providerPaymentId = UUID.randomUUID();
        Payment pending = pendingPayment(providerPaymentId);
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findByProviderAndProviderPaymentId(ProviderType.RAZORPAY, providerPaymentId.toString())).thenReturn(Optional.of(pending));
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        PaymentService service = service(repository, processor, eventPublisher);
        VerifiedWebhookEvent event = new VerifiedWebhookEvent(
                ProviderType.RAZORPAY, "evt-1", "payment.captured", providerPaymentId.toString(), ProviderPaymentStatus.SUCCEEDED, 50000,
                Map.of());

        service.applyProviderEvent(event);

        org.mockito.ArgumentCaptor<Payment> saved = org.mockito.ArgumentCaptor.forClass(Payment.class);
        verify(repository).save(saved.capture());
        assertEquals(PaymentStatus.CAPTURED, saved.getValue().status());
        assertEquals(50000, saved.getValue().capturedMinor());
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<EventEnvelope<PaymentSucceededV1>> envelope = org.mockito.ArgumentCaptor.forClass(EventEnvelope.class);
        verify(eventPublisher).publish(envelope.capture());
        assertEquals(pending.id(), envelope.getValue().payload().paymentId());
    }

    @Test
    void applyProviderEventFailsOnFailedAndPublishesPaymentFailed() {
        UUID providerPaymentId = UUID.randomUUID();
        Payment pending = pendingPayment(providerPaymentId);
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findByProviderAndProviderPaymentId(ProviderType.RAZORPAY, providerPaymentId.toString())).thenReturn(Optional.of(pending));
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        PaymentService service = service(repository, processor, eventPublisher);
        VerifiedWebhookEvent event = new VerifiedWebhookEvent(
                ProviderType.RAZORPAY, "evt-1", "payment.failed", providerPaymentId.toString(), ProviderPaymentStatus.FAILED, 50000,
                Map.of());

        service.applyProviderEvent(event);

        org.mockito.ArgumentCaptor<Payment> saved = org.mockito.ArgumentCaptor.forClass(Payment.class);
        verify(repository).save(saved.capture());
        assertEquals(PaymentStatus.FAILED, saved.getValue().status());
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<EventEnvelope<PaymentFailedV1>> envelope = org.mockito.ArgumentCaptor.forClass(EventEnvelope.class);
        verify(eventPublisher).publish(envelope.capture());
        assertEquals(pending.id(), envelope.getValue().payload().paymentId());
    }

    @Test
    void applyProviderEventAuthorizesOnPendingWithoutPublishingAnything() {
        UUID providerPaymentId = UUID.randomUUID();
        Payment pending = pendingPayment(providerPaymentId);
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findByProviderAndProviderPaymentId(ProviderType.RAZORPAY, providerPaymentId.toString())).thenReturn(Optional.of(pending));
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        PaymentService service = service(repository, processor, eventPublisher);
        VerifiedWebhookEvent event = new VerifiedWebhookEvent(
                ProviderType.RAZORPAY, "evt-1", "payment.authorized", providerPaymentId.toString(), ProviderPaymentStatus.PENDING, 50000,
                Map.of());

        service.applyProviderEvent(event);

        org.mockito.ArgumentCaptor<Payment> saved = org.mockito.ArgumentCaptor.forClass(Payment.class);
        verify(repository).save(saved.capture());
        assertEquals(PaymentStatus.AUTHORIZED, saved.getValue().status());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void applyProviderEventIsANoOpWhenNoMatchingPaymentExists() {
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findByProviderAndProviderPaymentId(any(), any())).thenReturn(Optional.empty());
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        PaymentService service = service(repository, processor, eventPublisher);
        VerifiedWebhookEvent event = new VerifiedWebhookEvent(
                ProviderType.RAZORPAY, "evt-1", "payment.captured", "unknown-ref", ProviderPaymentStatus.SUCCEEDED, 50000, Map.of());

        service.applyProviderEvent(event);

        verify(repository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void applyProviderEventIsANoOpWhenThePaymentIsAlreadyTerminal() {
        UUID providerPaymentId = UUID.randomUUID();
        Payment failed = pendingPayment(providerPaymentId).fail("declined", NOW.minusSeconds(10));
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findByProviderAndProviderPaymentId(ProviderType.RAZORPAY, providerPaymentId.toString())).thenReturn(Optional.of(failed));
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        PaymentService service = service(repository, processor, eventPublisher);
        VerifiedWebhookEvent event = new VerifiedWebhookEvent(
                ProviderType.RAZORPAY, "evt-2", "payment.captured", providerPaymentId.toString(), ProviderPaymentStatus.SUCCEEDED, 50000,
                Map.of());

        service.applyProviderEvent(event);

        verify(repository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void reconcileStatusCapturesWhenTheProviderReportsSucceeded() {
        UUID providerPaymentId = UUID.randomUUID();
        Payment pending = pendingPayment(providerPaymentId);
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findById(pending.id())).thenReturn(Optional.of(pending));
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        when(processor.fetchStatus(new ProviderPaymentRef(ProviderType.RAZORPAY, providerPaymentId.toString())))
                .thenReturn(ProviderPaymentStatus.SUCCEEDED);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        PaymentService service = service(repository, processor, eventPublisher);

        service.reconcileStatus(pending.id());

        org.mockito.ArgumentCaptor<Payment> saved = org.mockito.ArgumentCaptor.forClass(Payment.class);
        verify(repository).save(saved.capture());
        assertEquals(PaymentStatus.CAPTURED, saved.getValue().status());
        verify(eventPublisher).publish(any());
    }

    @Test
    void reconcileStatusIsANoOpWhenNoSuchPaymentExists() {
        UUID paymentId = UUID.randomUUID();
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findById(paymentId)).thenReturn(Optional.empty());
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentService service = service(repository, processor, mock(EventPublisher.class));

        service.reconcileStatus(paymentId);

        verify(processor, never()).fetchStatus(any());
        verify(repository, never()).save(any());
    }

    @Test
    void reconcileStatusIsANoOpWhenThePaymentIsAlreadyTerminal() {
        UUID providerPaymentId = UUID.randomUUID();
        Payment failed = pendingPayment(providerPaymentId).fail("declined", NOW.minusSeconds(10));
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findById(failed.id())).thenReturn(Optional.of(failed));
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentService service = service(repository, processor, mock(EventPublisher.class));

        service.reconcileStatus(failed.id());

        verify(processor, never()).fetchStatus(any());
        verify(repository, never()).save(any());
    }
}
