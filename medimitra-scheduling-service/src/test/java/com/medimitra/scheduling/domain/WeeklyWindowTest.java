package com.medimitra.scheduling.domain;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.DayOfWeek;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class WeeklyWindowTest {

    @Test
    void rejectsAStartTimeNotBeforeEndTime() {
        assertThrows(IllegalArgumentException.class, () -> new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(9, 0)));
    }
}
