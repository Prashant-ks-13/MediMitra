package com.medimitra.bookingsaga.application.port;

/** Coarse status {@link PaymentClient#fetchStatus} maps Payment's own status onto — all {@code SagaRecoveryJob} needs to decide its next step. */
public enum PaymentOutcome {
    CAPTURED,
    FAILED,
    PENDING
}
