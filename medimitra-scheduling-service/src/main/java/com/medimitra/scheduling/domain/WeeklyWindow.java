package com.medimitra.scheduling.domain;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;

/** One recurring weekly availability block, e.g. "Monday 09:00–13:00". */
public record WeeklyWindow(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {

    public WeeklyWindow {
        Objects.requireNonNull(dayOfWeek, "dayOfWeek");
        Objects.requireNonNull(startTime, "startTime");
        Objects.requireNonNull(endTime, "endTime");
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
    }
}
