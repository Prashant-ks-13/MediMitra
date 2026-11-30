package com.medimitra.payment.domain;

/**
 * A {@link Payment}'s lifecycle state (README section 10.8's state diagram, in full). Only
 * {@code CREATED}/{@code PENDING} are reached by this branch — {@code AUTHORIZED}/{@code CAPTURED}/
 * {@code FAILED}/{@code EXPIRED}/{@code VOIDED} are driven by webhook processing, and
 * {@code PARTIALLY_REFUNDED}/{@code REFUNDED} by the refund engine, both built in later branches.
 */
public enum PaymentStatus {
    CREATED,
    PENDING,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    EXPIRED,
    VOIDED,
    PARTIALLY_REFUNDED,
    REFUNDED
}
