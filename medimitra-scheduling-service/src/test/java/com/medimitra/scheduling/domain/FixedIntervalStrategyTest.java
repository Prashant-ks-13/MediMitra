package com.medimitra.scheduling.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FixedIntervalStrategyTest {

    private final FixedIntervalStrategy strategy = new FixedIntervalStrategy();

    @Test
    void generatesBackToBackSlotsCoveringTheWholeWindow() {
        AvailabilityTemplate template = new AvailabilityTemplate(
                UUID.randomUUID(), List.of(new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0))), 20,
                ZoneId.of("Asia/Kolkata"));
        LocalDate monday = LocalDate.of(2026, 1, 5);

        List<TimeRange> ranges = strategy.generate(template, monday);

        assertEquals(3, ranges.size());
        Instant expectedStart = ZonedDateTime.of(monday, LocalTime.of(9, 0), ZoneId.of("Asia/Kolkata")).toInstant();
        assertEquals(expectedStart, ranges.get(0).startAt());
        assertEquals(expectedStart.plusSeconds(20 * 60), ranges.get(0).endAt());
        assertEquals(ranges.get(0).endAt(), ranges.get(1).startAt());
        assertEquals(ranges.get(1).endAt(), ranges.get(2).startAt());
    }

    @Test
    void dropsATrailingPartialSlotThatDoesNotFit() {
        AvailabilityTemplate template = new AvailabilityTemplate(
                UUID.randomUUID(), List.of(new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(9, 50))), 20,
                ZoneId.of("UTC"));

        List<TimeRange> ranges = strategy.generate(template, LocalDate.of(2026, 1, 5));

        assertEquals(2, ranges.size());
    }

    @Test
    void generatesSlotsOnTheCorrectDayOfWeekWithinTheWeek() {
        AvailabilityTemplate template = new AvailabilityTemplate(
                UUID.randomUUID(), List.of(new WeeklyWindow(DayOfWeek.WEDNESDAY, LocalTime.of(9, 0), LocalTime.of(9, 20))), 20,
                ZoneId.of("UTC"));
        LocalDate monday = LocalDate.of(2026, 1, 5);

        List<TimeRange> ranges = strategy.generate(template, monday);

        assertEquals(1, ranges.size());
        assertEquals(LocalDate.of(2026, 1, 7), ranges.get(0).startAt().atZone(ZoneId.of("UTC")).toLocalDate());
    }
}
