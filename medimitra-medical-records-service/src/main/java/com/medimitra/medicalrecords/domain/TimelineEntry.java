package com.medimitra.medicalrecords.domain;

import java.time.Instant;

/** One entry in a patient's merged chronological history — either an {@link Encounter} or an {@link Observation}. */
public sealed interface TimelineEntry {
    Instant occurredAt();

    record EncounterEntry(Encounter encounter) implements TimelineEntry {
        @Override
        public Instant occurredAt() {
            return encounter.visitAt();
        }
    }

    record ObservationEntry(Observation observation) implements TimelineEntry {
        @Override
        public Instant occurredAt() {
            return observation.observedAt();
        }
    }
}
