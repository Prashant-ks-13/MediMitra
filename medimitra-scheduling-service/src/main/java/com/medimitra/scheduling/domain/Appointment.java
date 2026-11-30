package com.medimitra.scheduling.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * {@code holdId} mirrors the hold {@link Slot#holdId()} was claimed with, so {@code cancel} can
 * release the exact same hold it created — never a different one that may have since replaced it
 * after expiry. {@code bookedBy} may differ from {@code patientId} (a caregiver booking on a
 * patient's behalf, gated by {@code BOOK_ON_BEHALF} consent at the service layer) but only
 * {@code bookedBy} may cancel what they booked (README section 11.9). Pure domain object — no
 * Spring, JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record Appointment(
        UUID id,
        UUID slotId,
        UUID holdId,
        UUID patientId,
        UUID bookedBy,
        String mode,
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
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static Appointment hold(UUID id, UUID slotId, UUID holdId, UUID patientId, UUID bookedBy, String mode, Instant now) {
        return new Appointment(id, slotId, holdId, patientId, bookedBy, mode, AppointmentStatus.PENDING_PAYMENT, null, now, now);
    }

    public Appointment cancel(String reason, Instant now) {
        return new Appointment(id, slotId, holdId, patientId, bookedBy, mode, AppointmentStatus.CANCELLED, reason, createdAt, now);
    }

    public boolean isCancelled() {
        return status == AppointmentStatus.CANCELLED;
    }
}
