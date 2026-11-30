package com.medimitra.payment.domain;

/** Which payment provider processed (or will process) a {@link Payment} — README section 10.2's Strategy family. */
public enum ProviderType {
    RAZORPAY,
    STRIPE,
    ADYEN
}
