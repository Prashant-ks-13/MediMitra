package com.medimitra.scheduling.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** Back-to-back slots of exactly {@code template.slotMinutes()} with no gap between them. */
public final class FixedIntervalStrategy implements SlotGenerationStrategy {

    @Override
    public List<TimeRange> generate(AvailabilityTemplate template, LocalDate weekStart) {
        List<TimeRange> ranges = new ArrayList<>();
        for (WeeklyWindow window : template.windows()) {
            LocalDate date = weekStart.with(TemporalAdjusters.nextOrSame(window.dayOfWeek()));
            Instant windowStart = ZonedDateTime.of(date, window.startTime(), template.zone()).toInstant();
            Instant windowEnd = ZonedDateTime.of(date, window.endTime(), template.zone()).toInstant();
            Instant cursor = windowStart;
            while (!cursor.plus(template.slotMinutes(), ChronoUnit.MINUTES).isAfter(windowEnd)) {
                Instant slotEnd = cursor.plus(template.slotMinutes(), ChronoUnit.MINUTES);
                ranges.add(new TimeRange(cursor, slotEnd));
                cursor = slotEnd;
            }
        }
        return ranges;
    }
}
