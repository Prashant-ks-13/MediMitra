package com.medimitra.payment.domain;

/** README section 10.7's refund-policy table, by reason. {@code SAMPLE_REJECTED} is not reachable yet — Lab Order doesn't exist — but is modeled now, same reasoning as {@link BookingType#LAB_ORDER}. */
public enum RefundReason {
    PROVIDER_CANCELLED,
    PATIENT_CANCELLED,
    NO_SHOW,
    SAMPLE_REJECTED,
    SYSTEM_ERROR
}
