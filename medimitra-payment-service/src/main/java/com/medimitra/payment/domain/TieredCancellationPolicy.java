package com.medimitra.payment.domain;

import java.time.Duration;

/**
 * README section 10.7: patient cancels -> full, partial or none by time before the visit, per
 * clinic rules. Thresholds are constructor-configurable (defaults below) rather than hardcoded,
 * since the README explicitly calls these "per clinic, configurable". Requires
 * {@code context.timeBeforeVisit()} — fails loudly rather than guessing when it's missing, since
 * nothing currently supplies it (README section 6's {@code AppointmentCancelledV1} carries no
 * visit-timing data yet; wiring that is a deferred, cross-service contract change).
 */
public class TieredCancellationPolicy implements RefundPolicy {

    private final Duration fullRefundThreshold;
    private final Duration partialRefundThreshold;
    private final int partialRefundPercent;

    public TieredCancellationPolicy() {
        this(Duration.ofHours(48), Duration.ofHours(24), 50);
    }

    public TieredCancellationPolicy(Duration fullRefundThreshold, Duration partialRefundThreshold, int partialRefundPercent) {
        this.fullRefundThreshold = fullRefundThreshold;
        this.partialRefundThreshold = partialRefundThreshold;
        this.partialRefundPercent = partialRefundPercent;
    }

    @Override
    public long amountFor(Payment payment, CancellationContext context) {
        Duration timeBeforeVisit = context.timeBeforeVisit();
        if (timeBeforeVisit == null) {
            throw new IllegalArgumentException("TieredCancellationPolicy requires context.timeBeforeVisit()");
        }
        long refundable = payment.refundableMinor();
        if (timeBeforeVisit.compareTo(fullRefundThreshold) >= 0) {
            return refundable;
        }
        if (timeBeforeVisit.compareTo(partialRefundThreshold) >= 0) {
            return refundable * partialRefundPercent / 100;
        }
        return 0L;
    }
}
