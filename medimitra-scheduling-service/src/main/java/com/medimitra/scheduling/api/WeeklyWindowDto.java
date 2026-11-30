package com.medimitra.scheduling.api;

import com.medimitra.scheduling.domain.WeeklyWindow;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;

public record WeeklyWindowDto(@NotNull DayOfWeek dayOfWeek, @NotNull LocalTime startTime, @NotNull LocalTime endTime) {

    public static WeeklyWindowDto from(WeeklyWindow window) {
        return new WeeklyWindowDto(window.dayOfWeek(), window.startTime(), window.endTime());
    }

    public WeeklyWindow toDomain() {
        return new WeeklyWindow(dayOfWeek, startTime, endTime);
    }
}
