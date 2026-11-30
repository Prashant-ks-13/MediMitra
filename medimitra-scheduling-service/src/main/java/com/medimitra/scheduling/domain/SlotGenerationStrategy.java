package com.medimitra.scheduling.domain;

import java.time.LocalDate;
import java.util.List;

/** README section 11.9's {@code SlotGenerationStrategy} — pure time-range calculation, no persistence or ids. */
public interface SlotGenerationStrategy {
    List<TimeRange> generate(AvailabilityTemplate template, LocalDate weekStart);
}
