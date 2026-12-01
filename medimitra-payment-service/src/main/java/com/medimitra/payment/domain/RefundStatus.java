package com.medimitra.payment.domain;

/** A {@link Refund}'s lifecycle state — README section 10.8's second state diagram, in full. */
public enum RefundStatus {
    REQUESTED,
    APPROVED,
    REJECTED,
    SUBMITTED,
    SUCCEEDED,
    FAILED,
    RETRY_SCHEDULED,
    MANUAL_REVIEW
}
