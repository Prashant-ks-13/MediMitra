package com.medimitra.payment.domain;

/** README section 10.7's Strategy: each reason has its own policy; a zero result means the refund is rejected outright. */
public interface RefundPolicy {

    long amountFor(Payment payment, CancellationContext context);
}
