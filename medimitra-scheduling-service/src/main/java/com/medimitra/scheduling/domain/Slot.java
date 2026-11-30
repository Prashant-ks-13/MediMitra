package com.medimitra.scheduling.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One bookable time window for a doctor. {@code holdId}/{@code heldUntil} are null until the
 * hold-and-cancel feature claims the slot. Pure domain object — no Spring, JPA or Kafka imports,
 * enforced by {@code LayeredArchitectureTest}.
 */
public record Slot(UUID id, UUID doctorId, Instant startAt, Instant endAt, SlotStatus status, UUID holdId, Instant heldUntil, long version) {

    public Slot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(doctorId, "doctorId");
        Objects.requireNonNull(startAt, "startAt");
        Objects.requireNonNull(endAt, "endAt");
        Objects.requireNonNull(status, "status");
    }

    public static Slot open(UUID id, UUID doctorId, Instant startAt, Instant endAt) {
        return new Slot(id, doctorId, startAt, endAt, SlotStatus.OPEN, null, null, 0);
    }
}
