package com.medimitra.payment.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.RefundRepository;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.Refund;
import java.time.Duration;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * README section 10.9: "Every 15 minutes: payments or refunds stuck in a pending state beyond
 * their threshold are re-queried at the provider." Mirrors Scheduling's {@code HoldExpiryJob}/
 * {@code OutboxRelay}'s {@code @Scheduled(fixedDelayString = ...)} polling pattern. Only
 * {@code syncPending()} is built here — README section 11.11's {@code reconcileDaily(LocalDate)}
 * against provider settlement files is deliberately deferred: no concrete file format is
 * specified anywhere in the README, so building {@code SettlementReportPort} now would mean
 * inventing a contract from nothing, unlike this method's concrete, already-built
 * {@code fetchStatus}/{@code fetchRefundStatus} mechanism.
 */
public class ReconciliationJob {

    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final PaymentService paymentService;
    private final RefundService refundService;
    private final ClockProvider clockProvider;
    private final Duration staleThreshold;

    public ReconciliationJob(
            PaymentRepository payments, RefundRepository refunds, PaymentService paymentService, RefundService refundService,
            ClockProvider clockProvider, Duration staleThreshold) {
        this.payments = payments;
        this.refunds = refunds;
        this.paymentService = paymentService;
        this.refundService = refundService;
        this.clockProvider = clockProvider;
        this.staleThreshold = staleThreshold;
    }

    @Scheduled(fixedDelayString = "${medimitra.payment.reconciliation.fixed-delay-ms:900000}")
    public void syncPending() {
        Instant threshold = clockProvider.now().minus(staleThreshold);
        for (Payment payment : payments.findStalePending(threshold)) {
            paymentService.reconcileStatus(payment.id());
        }
        for (Refund refund : refunds.findStaleSubmitted(threshold)) {
            refundService.reconcileStatus(refund.id());
        }
    }
}
