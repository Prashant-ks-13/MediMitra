package com.medimitra.payment.domain;

/** README section 10.7: late payment / duplicate charge -> 100% of the affected charge, automatically. */
public class SystemErrorPolicy implements RefundPolicy {

    @Override
    public long amountFor(Payment payment, CancellationContext context) {
        return payment.refundableMinor();
    }
}
