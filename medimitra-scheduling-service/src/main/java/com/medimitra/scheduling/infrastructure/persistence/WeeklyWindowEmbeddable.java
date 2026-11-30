package com.medimitra.scheduling.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.LocalTime;

/** Package-private: embedded in {@link AvailabilityTemplateJpaEntity}'s windows collection table only. */
@Embeddable
class WeeklyWindowEmbeddable {

    @Column(nullable = false)
    private String dayOfWeek;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    protected WeeklyWindowEmbeddable() {
        // JPA
    }

    WeeklyWindowEmbeddable(String dayOfWeek, LocalTime startTime, LocalTime endTime) {
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    String getDayOfWeek() {
        return dayOfWeek;
    }

    LocalTime getStartTime() {
        return startTime;
    }

    LocalTime getEndTime() {
        return endTime;
    }
}
