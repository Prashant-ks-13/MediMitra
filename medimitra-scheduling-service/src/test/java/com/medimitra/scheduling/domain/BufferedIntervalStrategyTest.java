package com.medimitra.scheduling.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BufferedIntervalStrategyTest {

    @Test
    void leavesABufferGapAfterEachSlot() {
        BufferedIntervalStrategy strategy = new BufferedIntervalStrategy(Duration.ofMinutes(5));
        AvailabilityTemplate template = new AvailabilityTemplate(
                UUID.randomUUID(), List.of(new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0))), 20, ZoneId.of("UTC"));

        List<TimeRange> ranges = strategy.generate(template, LocalDate.of(2026, 1, 5));

        assertEquals(2, ranges.size());
        assertEquals(ranges.get(0).endAt().plusSeconds(5 * 60), ranges.get(1).startAt());
    }
}
