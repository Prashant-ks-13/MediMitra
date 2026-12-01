package com.medimitra.payment.domain;

/** README section 10.7: no-show -> usually none. Per-clinic configurability is a documented future enhancement, not built here. */
public class NoShowPolicy implements RefundPolicy {

    @Override
    public long amountFor(Payment payment, CancellationContext context) {
        return 0L;
    }
}
