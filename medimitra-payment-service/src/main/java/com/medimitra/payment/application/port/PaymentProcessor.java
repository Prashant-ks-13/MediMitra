package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.ProviderType;

/** README section 10.2 — ISP: only what every provider can do. {@code createIntent} is idempotent on {@code request.idempotencyKey()}. */
public interface PaymentProcessor {

    PaymentIntentResult createIntent(PaymentIntentRequest request);

    ProviderPaymentStatus fetchStatus(ProviderPaymentRef ref);

    ProviderType provider();
}
