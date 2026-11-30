package com.medimitra.medicalrecords.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.medimitra.common.core.Region;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ObservationTest {

    private final Instant observedAt = Instant.parse("2026-01-01T08:00:00Z");
    private final Instant now = Instant.parse("2026-01-01T09:00:00Z");

    private Observation recorded(BigDecimal value, BigDecimal refLow, BigDecimal refHigh) {
        return Observation.record(
                UUID.randomUUID(), UUID.randomUUID(), Region.IN, "HBA1C", "Hemoglobin A1c", value, "%", refLow, refHigh, observedAt, null, now);
    }

    @Test
    void flagsNormalWhenWithinRange() {
        Observation observation = recorded(new BigDecimal("5.5"), new BigDecimal("4.0"), new BigDecimal("6.0"));

        assertEquals(ObservationFlag.NORMAL, observation.flag());
        assertEquals(1, observation.version());
    }

    @Test
    void flagsLowWhenBelowRefLow() {
        Observation observation = recorded(new BigDecimal("3.0"), new BigDecimal("4.0"), new BigDecimal("6.0"));

        assertEquals(ObservationFlag.LOW, observation.flag());
    }

    @Test
    void flagsHighWhenAboveRefHigh() {
        Observation observation = recorded(new BigDecimal("9.0"), new BigDecimal("4.0"), new BigDecimal("6.0"));

        assertEquals(ObservationFlag.HIGH, observation.flag());
    }

    @Test
    void flagsNormalWhenNoRangeIsKnown() {
        Observation observation = recorded(new BigDecimal("999"), null, null);

        assertEquals(ObservationFlag.NORMAL, observation.flag());
    }

    @Test
    void correctBumpsVersionAndRecomputesFlagWithoutTouchingObservedAt() {
        Observation observation = recorded(new BigDecimal("5.5"), new BigDecimal("4.0"), new BigDecimal("6.0"));
        Instant correctedAt = now.plusSeconds(60);

        Observation corrected = observation.correct(new BigDecimal("9.0"), correctedAt);

        assertEquals(2, corrected.version());
        assertEquals(ObservationFlag.HIGH, corrected.flag());
        assertEquals(observedAt, corrected.observedAt());
        assertEquals(correctedAt, corrected.updatedAt());
    }
}
