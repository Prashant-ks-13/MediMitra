package com.medimitra.scheduling.domain;

import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * {@code holdId} mirrors the hold {@link Slot#holdId()} was claimed with, so {@code cancel} can
 * release the exact same hold it created — never a different one that may have since replaced it
 * after expiry. {@code bookedBy} may differ from {@code patientId} (a caregiver booking on a
 * patient's behalf, gated by {@code BOOK_ON_BEHALF} consent at the service layer) but only
 * {@code bookedBy} may cancel what they booked (README section 11.9). {@code region} is captured
 * once at creation from the booking request's own token, the same pattern used for Medical
 * Records' {@code Encounter}'s region — needed later when the hold-expiry job cancels this
 * appointment itself, with no inbound request to read a region from. {@code preferredMethod} is
 * the patient's own optional payment-method choice at booking time (a plain opaque string —
 * Scheduling doesn't own or validate Payment's {@code PaymentMethod} enum, same bounded-context
 * isolation as every other cross-service reference); null means no preference, and the Booking
 * Saga Orchestrator falls back to its own placeholder. Pure domain object — no Spring, JPA or
 * Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record Appointment(
        UUID id,
        UUID slotId,
        UUID holdId,
        UUID patientId,
        UUID bookedBy,
        String mode,
        String preferredMethod,
        Region region,
        AppointmentStatus status,
        String cancelledReason,
        Instant createdAt,
        Instant updatedAt) {

    public Appointment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(slotId, "slotId");
        Objects.requireNonNull(holdId, "holdId");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(bookedBy, "bookedBy");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static Appointment hold(
            UUID id, UUID slotId, UUID holdId, UUID patientId, UUID bookedBy, String mode, String preferredMethod, Region region, Instant now) {
        return new Appointment(id, slotId, holdId, patientId, bookedBy, mode, preferredMethod, region, AppointmentStatus.PENDING_PAYMENT, null, now, now);
    }

    public Appointment cancel(String reason, Instant now) {
        return new Appointment(
                id, slotId, holdId, patientId, bookedBy, mode, preferredMethod, region, AppointmentStatus.CANCELLED, reason, createdAt, now);
    }

    /** README section 12.2's {@code PENDING_PAYMENT --> EXPIRED} — the hold timed out, nobody cancelled it. */
    public Appointment expire(Instant now) {
        return new Appointment(
                id, slotId, holdId, patientId, bookedBy, mode, preferredMethod, region, AppointmentStatus.EXPIRED, null, createdAt, now);
    }

    /** README section 12.2's {@code PENDING_PAYMENT --> CONFIRMED} — only reached after Payment has synchronously verified a real capture. */
    public Appointment confirm(Instant now) {
        return new Appointment(
                id, slotId, holdId, patientId, bookedBy, mode, preferredMethod, region, AppointmentStatus.CONFIRMED, null, createdAt, now);
    }

    public boolean isCancelled() {
        return status == AppointmentStatus.CANCELLED;
    }

    public boolean isExpired() {
        return status == AppointmentStatus.EXPIRED;
    }

    public boolean isPendingPayment() {
        return status == AppointmentStatus.PENDING_PAYMENT;
    }
}
