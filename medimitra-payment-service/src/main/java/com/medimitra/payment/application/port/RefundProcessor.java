package com.medimitra.payment.application.port;

/** README section 10.2 — ISP: a provider that cannot do partial refunds simply doesn't implement this. {@code refund} is idempotent on {@code request.idempotencyKey()}. */
public interface RefundProcessor {

    RefundResult refund(RefundRequest request);

    ProviderRefundStatus fetchRefundStatus(ProviderRefundRef ref);
}
