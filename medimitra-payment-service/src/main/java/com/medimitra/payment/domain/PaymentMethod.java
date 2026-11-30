package com.medimitra.payment.domain;

/** README section 5's region-specific trusted local methods (India/EU/US), unified into one enum. */
public enum PaymentMethod {
    UPI,
    CARD,
    NETBANKING,
    WALLET,
    SEPA_DEBIT,
    ACH,
    APPLE_PAY,
    GOOGLE_PAY
}
