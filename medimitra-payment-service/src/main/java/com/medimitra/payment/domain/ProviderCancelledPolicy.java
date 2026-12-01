package com.medimitra.payment.domain;

/** README section 10.7: doctor or lab cancels -> 100% automatically. */
public class ProviderCancelledPolicy implements RefundPolicy {

    @Override
    public long amountFor(Payment payment, CancellationContext context) {
        return payment.refundableMinor();
    }
}
