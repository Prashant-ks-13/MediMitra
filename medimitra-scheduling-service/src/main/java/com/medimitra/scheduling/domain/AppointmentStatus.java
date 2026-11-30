package com.medimitra.scheduling.domain;

/** An {@link Appointment}'s lifecycle state. {@code CONFIRMED}/{@code CHECKED_IN}/{@code COMPLETED} are deferred until Payment exists — only {@code PENDING_PAYMENT} and {@code CANCELLED} are reachable here. */
public enum AppointmentStatus {
    PENDING_PAYMENT,
    CANCELLED
}
