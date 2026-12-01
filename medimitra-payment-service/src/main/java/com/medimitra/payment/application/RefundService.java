package com.medimitra.payment.application;

import com.medimitra.common.contracts.event.RefundSucceededV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.payment.PaymentErrorCodes;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.ProviderRefundRef;
import com.medimitra.payment.application.port.ProviderRefundStatus;
import com.medimitra.payment.application.port.RefundProcessor;
import com.medimitra.payment.application.port.RefundRepository;
import com.medimitra.payment.application.port.RefundRequest;
import com.medimitra.payment.application.port.RefundResult;
import com.medimitra.payment.domain.CancellationContext;
import com.medimitra.payment.domain.LedgerAccounts;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.PaymentStatus;
import com.medimitra.payment.domain.Refund;
import com.medimitra.payment.domain.RefundPolicyResolver;
import com.medimitra.payment.domain.RefundReason;
import java.time.Instant;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code POST /payments/{id}/refund}. {@code requestRefund} resolves the policy, approves
 * or rejects, then submits to the provider synchronously in the same call — there is no separate
 * async queue in this codebase. A refund the provider leaves {@code SUBMITTED} (pending async
 * confirmation) stays {@code SUBMITTED} until a future branch's refund-webhook handling or
 * reconciliation poll resolves it — not built here (README section 10.7's provider call is
 * idempotent on {@code refund.id}, so a later retry of the same {@code reasonRef} is always safe).
 */
public class RefundService {

    private final RefundRepository refunds;
    private final PaymentRepository payments;
    private final RefundPolicyResolver policies;
    private final PaymentProcessorFactory factory;
    private final LedgerService ledgerService;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public RefundService(
            RefundRepository refunds, PaymentRepository payments, RefundPolicyResolver policies, PaymentProcessorFactory factory,
            LedgerService ledgerService, EventPublisher eventPublisher, ClockProvider clockProvider, IdGenerator idGenerator) {
        this.refunds = refunds;
        this.payments = payments;
        this.policies = policies;
        this.factory = factory;
        this.ledgerService = ledgerService;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    @Transactional
    public Refund requestRefund(UUID paymentId, RefundReason reason, String reasonRef, CancellationContext context, Region region) {
        Payment payment = payments
                .findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(PaymentErrorCodes.PAYMENT_NOT_FOUND, "no payment " + paymentId));
        if (payment.status() != PaymentStatus.CAPTURED && payment.status() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new ConflictException(PaymentErrorCodes.PAYMENT_NOT_REFUNDABLE, "payment " + paymentId + " is " + payment.status());
        }
        if (refunds.existsByPaymentIdAndReasonRef(paymentId, reasonRef)) {
            throw new ConflictException(PaymentErrorCodes.REFUND_ALREADY_EXISTS, "a refund already exists for " + paymentId + "/" + reasonRef);
        }
        Instant now = clockProvider.now();
        long amountMinor = Math.min(policies.resolve(reason).amountFor(payment, context), payment.refundableMinor());
        Refund refund = Refund.request(idGenerator.newId(), paymentId, reasonRef, amountMinor, now);
        if (amountMinor <= 0) {
            Refund rejected = refund.reject(now);
            refunds.save(rejected);
            return rejected;
        }
        Refund approved = refund.approve(now);
        refunds.save(approved);
        return submit(approved, payment, region);
    }

    private Refund submit(Refund refund, Payment payment, Region region) {
        Instant now = clockProvider.now();
        Refund submitted = refund.submit(now);
        refunds.save(submitted);
        RefundProcessor processor = factory.refundProcessorFor(payment.provider());
        RefundResult result = processor.refund(
                new RefundRequest(submitted.id().toString(), payment.providerPaymentId(), new Money(submitted.amountMinor(), payment.amount().currency())));
        return applyResult(submitted, payment, result, region);
    }

    private Refund applyResult(Refund refund, Payment payment, RefundResult result, Region region) {
        Instant now = clockProvider.now();
        return switch (result.status()) {
            case SUBMITTED -> {
                Refund acknowledged = refund.withProviderRefundId(result.providerRef().providerRefundId(), now);
                refunds.save(acknowledged);
                yield acknowledged;
            }
            case SUCCEEDED -> succeed(refund, payment, result.providerRef(), region, now);
            case FAILED -> {
                Refund failed = refund.fail("provider declined", 5, now);
                refunds.save(failed);
                yield failed;
            }
        };
    }

    /**
     * README section 10.9: {@code ReconciliationJob.syncPending()} re-queries the provider for a
     * refund stuck {@code SUBMITTED} past the staleness threshold. No-op if either side of the
     * refund can no longer be found, or the refund already reached a terminal state.
     */
    @Transactional
    public void reconcileStatus(UUID refundId) {
        Refund refund = refunds.findById(refundId).orElse(null);
        if (refund == null || refund.isTerminal()) {
            return;
        }
        Payment payment = payments.findById(refund.paymentId()).orElse(null);
        if (payment == null) {
            return;
        }
        RefundProcessor processor = factory.refundProcessorFor(payment.provider());
        ProviderRefundStatus status = processor.fetchRefundStatus(new ProviderRefundRef(payment.provider(), refund.providerRefundId()));
        Instant now = clockProvider.now();
        switch (status) {
            case SUBMITTED -> {
                // still pending at the provider; nothing to change yet.
            }
            case SUCCEEDED -> succeed(refund, payment, new ProviderRefundRef(payment.provider(), refund.providerRefundId()), payment.region(), now);
            case FAILED -> refunds.save(refund.fail("provider reports declined (reconciliation)", 5, now));
        }
    }

    private Refund succeed(Refund refund, Payment payment, ProviderRefundRef providerRef, Region region, Instant now) {
        Refund succeeded = refund.succeed(providerRef.providerRefundId(), now);
        refunds.save(succeeded);
        payments.save(payment.applyRefund(succeeded.amountMinor(), now));
        ledgerService.record(new LedgerTransaction(
                LedgerAccounts.PATIENT_RECEIVABLES, LedgerAccounts.providerClearing(payment.provider()), succeeded.amountMinor(),
                payment.amount().currency(), succeeded.id(), "REFUND"));
        eventPublisher.publish(EventEnvelope.<RefundSucceededV1>builder()
                .eventId(idGenerator.newId())
                .eventType("succeeded")
                .aggregateType("refund")
                .aggregateId(succeeded.id().toString())
                .region(region)
                .occurredAt(now)
                .producer("payment")
                .payload(new RefundSucceededV1(succeeded.id(), payment.id(), new Money(succeeded.amountMinor(), payment.amount().currency()), now))
                .build());
        return succeeded;
    }
}
