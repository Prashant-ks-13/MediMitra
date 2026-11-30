package com.medimitra.scheduling.domain;

/**
 * An {@link Appointment}'s lifecycle state. {@code CONFIRMED}/{@code CHECKED_IN}/{@code COMPLETED}
 * are deferred until Payment exists. {@code EXPIRED} (README section 12.2's
 * {@code PENDING_PAYMENT --> EXPIRED}) is distinct from {@code CANCELLED} — a hold that simply
 * timed out, versus one the booker actively cancelled.
 */
public enum AppointmentStatus {
    PENDING_PAYMENT,
    CANCELLED,
    EXPIRED
}
