package com.medimitra.payment.application;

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
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.payment.application.port.LedgerRepository;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.ProviderPaymentRef;
import com.medimitra.payment.application.port.ProviderPaymentStatus;
import com.medimitra.payment.application.port.ProviderRefundRef;
import com.medimitra.payment.application.port.ProviderRefundStatus;
import com.medimitra.payment.application.port.RefundProcessor;
import com.medimitra.payment.application.port.RefundRepository;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.ProviderType;
import com.medimitra.payment.domain.Refund;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** {@link PaymentService}/{@link RefundService} aren't mocked here — see Scheduling's {@code HoldExpiryJobTest} Javadoc for why; real instances wired with mocked ports are used instead. */
class ReconciliationJobTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:30:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private PaymentProcessor refundCapableProcessor() {
        PaymentProcessor processor = mock(PaymentProcessor.class, withSettings().extraInterfaces(RefundProcessor.class));
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        return processor;
    }

    private ReconciliationJob job(PaymentRepository payments, RefundRepository refunds, PaymentProcessor processor) {
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(processor), new PaymentRoutingConfig(Map.of()));
        LedgerService ledgerService = new LedgerService(mock(LedgerRepository.class), clockProvider, new RandomIdGenerator());
        PaymentService paymentService = new PaymentService(payments, factory, ledgerService, mock(EventPublisher.class), clockProvider, new RandomIdGenerator());
        RefundService refundService = new RefundService(
                refunds, payments, new com.medimitra.payment.domain.RefundPolicyResolver(Map.of()), factory, ledgerService,
                mock(EventPublisher.class), clockProvider, new RandomIdGenerator());
        return new ReconciliationJob(payments, refunds, paymentService, refundService, clockProvider, Duration.ofMinutes(15));
    }

    private Payment stalePendingPayment(String providerPaymentId) {
        return Payment
                .create(UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"), ProviderType.RAZORPAY, Region.IN, NOW.minusSeconds(3600))
                .markPending(providerPaymentId, NOW.minusSeconds(3600));
    }

    @Test
    void syncPendingReconcilesEveryStalePaymentAndRefund() {
        Payment payment = stalePendingPayment("order_1");
        PaymentRepository payments = mock(PaymentRepository.class);
        when(payments.findStalePending(any())).thenReturn(List.of(payment));
        when(payments.findById(payment.id())).thenReturn(Optional.of(payment));
        Refund refund = Refund
                .request(UUID.randomUUID(), UUID.randomUUID(), "ref-1", 20000, NOW.minusSeconds(3600))
                .approve(NOW.minusSeconds(3600))
                .submit(NOW.minusSeconds(3600))
                .withProviderRefundId("rfnd_1", NOW.minusSeconds(3600));
        Payment refundPayment = Payment
                .create(refund.paymentId(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"), ProviderType.RAZORPAY, Region.IN, NOW.minusSeconds(7200))
                .markPending("order_2", NOW.minusSeconds(7200))
                .capture(50000, NOW.minusSeconds(7200));
        RefundRepository refunds = mock(RefundRepository.class);
        when(refunds.findStaleSubmitted(any())).thenReturn(List.of(refund));
        when(refunds.findById(refund.id())).thenReturn(Optional.of(refund));
        when(payments.findById(refund.paymentId())).thenReturn(Optional.of(refundPayment));
        PaymentProcessor processor = refundCapableProcessor();
        when(processor.fetchStatus(new ProviderPaymentRef(ProviderType.RAZORPAY, "order_1"))).thenReturn(ProviderPaymentStatus.SUCCEEDED);
        when(((RefundProcessor) processor).fetchRefundStatus(new ProviderRefundRef(ProviderType.RAZORPAY, "rfnd_1"))).thenReturn(ProviderRefundStatus.SUCCEEDED);

        job(payments, refunds, processor).syncPending();

        // Twice: once for the stale pending payment's own capture, once for the refund applying itself to its (separate) payment.
        verify(payments, org.mockito.Mockito.times(2)).save(any());
        verify(refunds).save(any());
    }

    @Test
    void syncPendingDoesNothingWhenNothingIsStale() {
        PaymentRepository payments = mock(PaymentRepository.class);
        when(payments.findStalePending(any())).thenReturn(List.of());
        RefundRepository refunds = mock(RefundRepository.class);
        when(refunds.findStaleSubmitted(any())).thenReturn(List.of());
        PaymentProcessor processor = refundCapableProcessor();

        job(payments, refunds, processor).syncPending();

        verify(payments, never()).save(any());
        verify(refunds, never()).save(any());
    }
}
