package com.medimitra.common.contracts.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Published by the Booking Saga Orchestrator on {@code booking.failed} (README section 10.5):
 * either the hold expired before payment could be verified (late payment, refunded automatically)
 * or the payment itself failed. Notification consumes it to tell the user; no consumer exists yet
 * (Notification isn't built), same deferred-dependency pattern as {@code UserRegisteredV1} before
 * Identity & Access existed.
 */
public record BookingFailedV1(UUID appointmentId, UUID paymentId, String reason, Instant failedAt) {
}
