package com.medimitra.common.contracts.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Published by the Booking Saga Orchestrator on {@code booking.failed} (README section 10.5) —
 * generalizes {@link BookingFailedV1} with {@code bookingType} now that the saga also drives Lab
 * Order, not just Scheduling; {@code bookingReferenceId} replaces {@code appointmentId}.
 * {@code V1} is never changed in place (common-module governance); since {@code V1} has no real
 * consumer yet (Notification isn't built), the orchestrator moves to publishing only {@code V2}
 * rather than publishing both.
 */
public record BookingFailedV2(UUID bookingReferenceId, UUID paymentId, BookingType bookingType, String reason, Instant failedAt) {
}
