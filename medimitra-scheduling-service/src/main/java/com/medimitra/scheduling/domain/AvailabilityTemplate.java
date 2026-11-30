package com.medimitra.scheduling.domain;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A doctor's recurring weekly availability pattern (README section 11.9's {@code <<prototype>>} —
 * {@link #copyForWeek} is a no-op identity return, not a deep clone: the record is already
 * immutable, and nothing about it varies per week; the method exists for LLD fidelity and as the
 * natural extension point if week-specific overrides are ever needed). One template per doctor —
 * resubmitting replaces the previous one. Pure domain object — no Spring, JPA or Kafka imports,
 * enforced by {@code LayeredArchitectureTest}.
 */
public record AvailabilityTemplate(UUID doctorId, List<WeeklyWindow> windows, int slotMinutes, ZoneId zone) {

    public AvailabilityTemplate {
        Objects.requireNonNull(doctorId, "doctorId");
        Objects.requireNonNull(zone, "zone");
        windows = windows == null ? List.of() : List.copyOf(windows);
        if (slotMinutes <= 0) {
            throw new IllegalArgumentException("slotMinutes must be positive");
        }
    }

    public AvailabilityTemplate copyForWeek(LocalDate weekStart) {
        return this;
    }
}
