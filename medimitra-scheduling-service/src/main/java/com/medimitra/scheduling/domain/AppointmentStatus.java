package com.medimitra.scheduling.domain;

/**
 * An {@link Appointment}'s lifecycle state. {@code CHECKED_IN}/{@code COMPLETED} are deferred
 * until the booking-saga orchestrator and the rest of its downstream flow exist. {@code EXPIRED}
 * (README section 12.2's {@code PENDING_PAYMENT --> EXPIRED}) is distinct from {@code CANCELLED}
 * — a hold that simply timed out, versus one the booker actively cancelled. {@code CONFIRMED}
 * (README section 12.2's {@code PENDING_PAYMENT --> CONFIRMED}) is only reached once Payment has
 * synchronously verified a real captured payment — see {@code BookingService.confirm}.
 */
public enum AppointmentStatus {
    PENDING_PAYMENT,
    CANCELLED,
    EXPIRED,
    CONFIRMED
}
