package com.medimitra.payment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.payment.application.port.LedgerRepository;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.ProviderRefundRef;
import com.medimitra.payment.application.port.ProviderRefundStatus;
import com.medimitra.payment.application.port.RefundProcessor;
import com.medimitra.payment.application.port.RefundRepository;
import com.medimitra.payment.application.port.RefundResult;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.CancellationContext;
import com.medimitra.payment.domain.NoShowPolicy;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.PaymentStatus;
import com.medimitra.payment.domain.ProviderCancelledPolicy;
import com.medimitra.payment.domain.ProviderType;
import com.medimitra.payment.domain.Refund;
import com.medimitra.payment.domain.RefundPolicyResolver;
import com.medimitra.payment.domain.RefundReason;
import com.medimitra.payment.domain.RefundStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefundServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    /** Mockito mock implementing both interfaces, matching the real adapters. */
    private PaymentProcessor refundCapableProcessor() {
        PaymentProcessor processor = mock(PaymentProcessor.class, withSettings().extraInterfaces(RefundProcessor.class));
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        return processor;
    }

    private RefundService service(RefundRepository refunds, PaymentRepository payments, PaymentProcessor processor, EventPublisher eventPublisher) {
        PaymentProcessorFactory factory = new PaymentProcessorFactory(java.util.List.of(processor), new PaymentRoutingConfig(Map.of()));
        RefundPolicyResolver resolver = new RefundPolicyResolver(
                Map.of(RefundReason.PROVIDER_CANCELLED, new ProviderCancelledPolicy(), RefundReason.NO_SHOW, new NoShowPolicy()));
        LedgerService ledgerService = new LedgerService(mock(LedgerRepository.class), clockProvider, new RandomIdGenerator());
        return new RefundService(refunds, payments, resolver, factory, ledgerService, eventPublisher, clockProvider, new RandomIdGenerator());
    }

    private Payment capturedPayment() {
        return Payment
                .create(
                        UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                        ProviderType.RAZORPAY, Region.IN, NOW.minusSeconds(120))
                .markPending("order_abc", NOW.minusSeconds(90))
                .capture(50000, NOW.minusSeconds(60));
    }

    @Test
    void requestRefundRejectsImmediatelyWhenThePolicyAmountIsZero() {
        Payment payment = capturedPayment();
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(payment.id())).thenReturn(Optional.of(payment));
        RefundRepository refundRepository = mock(RefundRepository.class);
        PaymentProcessor processor = refundCapableProcessor();
        RefundService service = service(refundRepository, paymentRepository, processor, mock(EventPublisher.class));

        Refund refund = service.requestRefund(payment.id(), RefundReason.NO_SHOW, "NO_SHOW:" + payment.id(), CancellationContext.EMPTY, Region.IN);

        assertEquals(RefundStatus.REJECTED, refund.status());
        verify((RefundProcessor) processor, never()).refund(any());
    }

    @Test
    void requestRefundSucceedsSynchronouslyAndAppliesItToThePayment() {
        Payment payment = capturedPayment();
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(payment.id())).thenReturn(Optional.of(payment));
        RefundRepository refundRepository = mock(RefundRepository.class);
        PaymentProcessor processor = refundCapableProcessor();
        when(((RefundProcessor) processor).refund(any())).thenReturn(
                new RefundResult(new ProviderRefundRef(ProviderType.RAZORPAY, "rfnd_1"), ProviderRefundStatus.SUCCEEDED));
        EventPublisher eventPublisher = mock(EventPublisher.class);
        RefundService service = service(refundRepository, paymentRepository, processor, eventPublisher);

        Refund refund = service.requestRefund(
                payment.id(), RefundReason.PROVIDER_CANCELLED, "PROVIDER_CANCELLED:" + payment.id(), CancellationContext.EMPTY, Region.IN);

        assertEquals(RefundStatus.SUCCEEDED, refund.status());
        assertEquals("rfnd_1", refund.providerRefundId());
        org.mockito.ArgumentCaptor<Payment> savedPayment = org.mockito.ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(savedPayment.capture());
        assertEquals(PaymentStatus.REFUNDED, savedPayment.getValue().status());
        verify(eventPublisher).publish(any());
    }

    @Test
    void requestRefundSchedulesARetryWhenTheProviderDeclines() {
        Payment payment = capturedPayment();
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(payment.id())).thenReturn(Optional.of(payment));
        RefundRepository refundRepository = mock(RefundRepository.class);
        PaymentProcessor processor = refundCapableProcessor();
        when(((RefundProcessor) processor).refund(any())).thenReturn(
                new RefundResult(new ProviderRefundRef(ProviderType.RAZORPAY, "rfnd_1"), ProviderRefundStatus.FAILED));
        EventPublisher eventPublisher = mock(EventPublisher.class);
        RefundService service = service(refundRepository, paymentRepository, processor, eventPublisher);

        Refund refund = service.requestRefund(
                payment.id(), RefundReason.PROVIDER_CANCELLED, "PROVIDER_CANCELLED:" + payment.id(), CancellationContext.EMPTY, Region.IN);

        assertEquals(RefundStatus.RETRY_SCHEDULED, refund.status());
        verify(paymentRepository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void requestRefundAcknowledgesTheProviderRefundIdWhenStillSubmitted() {
        Payment payment = capturedPayment();
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(payment.id())).thenReturn(Optional.of(payment));
        RefundRepository refundRepository = mock(RefundRepository.class);
        PaymentProcessor processor = refundCapableProcessor();
        when(((RefundProcessor) processor).refund(any())).thenReturn(
                new RefundResult(new ProviderRefundRef(ProviderType.RAZORPAY, "rfnd_1"), ProviderRefundStatus.SUBMITTED));
        RefundService service = service(refundRepository, paymentRepository, processor, mock(EventPublisher.class));

        Refund refund = service.requestRefund(
                payment.id(), RefundReason.PROVIDER_CANCELLED, "PROVIDER_CANCELLED:" + payment.id(), CancellationContext.EMPTY, Region.IN);

        assertEquals(RefundStatus.SUBMITTED, refund.status());
        assertEquals("rfnd_1", refund.providerRefundId());
        verify(paymentRepository, never()).save(any());
    }

    private Refund submittedRefund(Payment payment, String providerRefundId) {
        return Refund
                .request(UUID.randomUUID(), payment.id(), "PROVIDER_CANCELLED:" + payment.id(), 50000, NOW.minusSeconds(60))
                .approve(NOW.minusSeconds(50))
                .submit(NOW.minusSeconds(40))
                .withProviderRefundId(providerRefundId, NOW.minusSeconds(40));
    }

    @Test
    void reconcileStatusSucceedsWhenTheProviderReportsSucceeded() {
        Payment payment = capturedPayment();
        Refund submitted = submittedRefund(payment, "rfnd_1");
        RefundRepository refundRepository = mock(RefundRepository.class);
        when(refundRepository.findById(submitted.id())).thenReturn(Optional.of(submitted));
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(payment.id())).thenReturn(Optional.of(payment));
        PaymentProcessor processor = refundCapableProcessor();
        when(((RefundProcessor) processor).fetchRefundStatus(new ProviderRefundRef(ProviderType.RAZORPAY, "rfnd_1")))
                .thenReturn(ProviderRefundStatus.SUCCEEDED);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        RefundService service = service(refundRepository, paymentRepository, processor, eventPublisher);

        service.reconcileStatus(submitted.id());

        org.mockito.ArgumentCaptor<Refund> saved = org.mockito.ArgumentCaptor.forClass(Refund.class);
        verify(refundRepository).save(saved.capture());
        assertEquals(RefundStatus.SUCCEEDED, saved.getValue().status());
        verify(eventPublisher).publish(any());
    }

    @Test
    void reconcileStatusDoesNothingWhileStillSubmitted() {
        Payment payment = capturedPayment();
        Refund submitted = submittedRefund(payment, "rfnd_1");
        RefundRepository refundRepository = mock(RefundRepository.class);
        when(refundRepository.findById(submitted.id())).thenReturn(Optional.of(submitted));
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(payment.id())).thenReturn(Optional.of(payment));
        PaymentProcessor processor = refundCapableProcessor();
        when(((RefundProcessor) processor).fetchRefundStatus(new ProviderRefundRef(ProviderType.RAZORPAY, "rfnd_1")))
                .thenReturn(ProviderRefundStatus.SUBMITTED);
        RefundService service = service(refundRepository, paymentRepository, processor, mock(EventPublisher.class));

        service.reconcileStatus(submitted.id());

        verify(refundRepository, never()).save(any());
    }

    @Test
    void reconcileStatusIsANoOpWhenNoSuchRefundExists() {
        UUID refundId = UUID.randomUUID();
        RefundRepository refundRepository = mock(RefundRepository.class);
        when(refundRepository.findById(refundId)).thenReturn(Optional.empty());
        RefundService service = service(refundRepository, mock(PaymentRepository.class), refundCapableProcessor(), mock(EventPublisher.class));

        service.reconcileStatus(refundId);

        verify(refundRepository, never()).save(any());
    }

    @Test
    void requestRefundRejectsWhenThePaymentIsNotCaptured() {
        Payment pending = Payment
                .create(
                        UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                        ProviderType.RAZORPAY, Region.IN, NOW)
                .markPending("order_abc", NOW);
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(pending.id())).thenReturn(Optional.of(pending));
        RefundService service = service(mock(RefundRepository.class), paymentRepository, refundCapableProcessor(), mock(EventPublisher.class));

        assertThrows(
                ConflictException.class,
                () -> service.requestRefund(pending.id(), RefundReason.PROVIDER_CANCELLED, "ref-1", CancellationContext.EMPTY, Region.IN));
    }

    @Test
    void requestRefundRejectsWhenNoSuchPaymentExists() {
        UUID paymentId = UUID.randomUUID();
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.empty());
        RefundService service = service(mock(RefundRepository.class), paymentRepository, refundCapableProcessor(), mock(EventPublisher.class));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.requestRefund(paymentId, RefundReason.PROVIDER_CANCELLED, "ref-1", CancellationContext.EMPTY, Region.IN));
    }

    @Test
    void requestRefundRejectsADuplicateReasonRef() {
        Payment payment = capturedPayment();
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        when(paymentRepository.findById(payment.id())).thenReturn(Optional.of(payment));
        RefundRepository refundRepository = mock(RefundRepository.class);
        when(refundRepository.existsByPaymentIdAndReasonRef(payment.id(), "dup-ref")).thenReturn(true);
        RefundService service = service(refundRepository, paymentRepository, refundCapableProcessor(), mock(EventPublisher.class));

        assertThrows(
                ConflictException.class,
                () -> service.requestRefund(payment.id(), RefundReason.PROVIDER_CANCELLED, "dup-ref", CancellationContext.EMPTY, Region.IN));
    }
}
