package com.medimitra.payment.domain;

import java.time.Duration;

/**
 * Whatever a {@link RefundPolicy} needs beyond the {@link Payment} itself. {@code timeBeforeVisit}
 * is {@code null} when the caller can't supply it (e.g. reasons other than
 * {@link RefundReason#PATIENT_CANCELLED} don't need it) — {@code TieredCancellationPolicy} requires
 * it and fails loudly rather than guessing if it's missing.
 */
public record CancellationContext(Duration timeBeforeVisit) {

    public static final CancellationContext EMPTY = new CancellationContext(null);
}
