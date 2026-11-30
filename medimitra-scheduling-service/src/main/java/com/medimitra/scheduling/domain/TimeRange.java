package com.medimitra.scheduling.domain;

import java.time.Instant;

/** A pure time window a {@link SlotGenerationStrategy} produces; the application layer turns each one into a {@link Slot} with an id. */
public record TimeRange(Instant startAt, Instant endAt) {
}
