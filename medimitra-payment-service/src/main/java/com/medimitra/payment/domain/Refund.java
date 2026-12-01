package com.medimitra.payment.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One refund against a {@link Payment}. {@code reasonRef} is the caller-supplied tag backing
 * README section 10.1's {@code UNIQUE(payment_id, reason_ref)} guarantee — "each refund issued
 * once" — e.g. {@code "LATE_PAYMENT:<bookingId>"} (README section 10.5's own example). Pure
 * domain object — no Spring, JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record Refund(
        UUID id,
        UUID paymentId,
        String reasonRef,
        long amountMinor,
        RefundStatus status,
        String providerRefundId,
        String failureReason,
        int attempts,
        long version,
        Instant createdAt,
        Instant updatedAt) {

    public Refund {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(paymentId, "paymentId");
        Objects.requireNonNull(reasonRef, "reasonRef");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static Refund request(UUID id, UUID paymentId, String reasonRef, long amountMinor, Instant now) {
        return new Refund(id, paymentId, reasonRef, amountMinor, RefundStatus.REQUESTED, null, null, 0, 0, now, now);
    }

    /** README section 10.8: {@code REQUESTED --> APPROVED} — the policy amount was greater than zero and the cap check passed. */
    public Refund approve(Instant now) {
        return withStatus(RefundStatus.APPROVED, now);
    }

    /** README section 10.8: {@code REQUESTED --> REJECTED} — the policy amount was zero. */
    public Refund reject(Instant now) {
        return withStatus(RefundStatus.REJECTED, now);
    }

    /** README section 10.8: {@code APPROVED/RETRY_SCHEDULED/MANUAL_REVIEW --> SUBMITTED} — the provider call was made. */
    public Refund submit(Instant now) {
        return withStatus(RefundStatus.SUBMITTED, now);
    }

    /**
     * Records the provider's own reference for this refund without changing status — the provider
     * hands one back as soon as the refund call is accepted, before it actually settles. Without
     * this, {@code ReconciliationJob} would have nothing to poll {@code fetchRefundStatus} with
     * for a refund still sitting in {@code SUBMITTED}.
     */
    public Refund withProviderRefundId(String providerRefundId, Instant now) {
        return new Refund(id, paymentId, reasonRef, amountMinor, status, providerRefundId, failureReason, attempts, version + 1, createdAt, now);
    }

    /** README section 10.8: {@code SUBMITTED --> SUCCEEDED}. */
    public Refund succeed(String providerRefundId, Instant now) {
        return new Refund(
                id, paymentId, reasonRef, amountMinor, RefundStatus.SUCCEEDED, providerRefundId, null, attempts, version + 1, createdAt,
                now);
    }

    /**
     * README section 10.8: {@code SUBMITTED --> FAILED}, then immediately on to
     * {@code RETRY_SCHEDULED} (attempts left) or {@code MANUAL_REVIEW} (exhausted) — collapsed
     * into one call since nothing observes the transient {@code FAILED} state itself. Actually
     * scheduling the retry (the backoff timer) is a background job, deferred to the reconciliation
     * branch — this only records that a retry is warranted.
     */
    public Refund fail(String reason, int maxAttempts, Instant now) {
        int nextAttempts = attempts + 1;
        RefundStatus next = nextAttempts < maxAttempts ? RefundStatus.RETRY_SCHEDULED : RefundStatus.MANUAL_REVIEW;
        return new Refund(id, paymentId, reasonRef, amountMinor, next, providerRefundId, reason, nextAttempts, version + 1, createdAt, now);
    }

    /** README section 10.8: {@code MANUAL_REVIEW --> SUCCEEDED} — resolved off-platform, evidence attached. */
    public Refund resolveManually(Instant now) {
        return withStatus(RefundStatus.SUCCEEDED, now);
    }

    public boolean isTerminal() {
        return status == RefundStatus.SUCCEEDED || status == RefundStatus.REJECTED;
    }

    private Refund withStatus(RefundStatus newStatus, Instant now) {
        return new Refund(
                id, paymentId, reasonRef, amountMinor, newStatus, providerRefundId, failureReason, attempts, version + 1, createdAt, now);
    }
}
