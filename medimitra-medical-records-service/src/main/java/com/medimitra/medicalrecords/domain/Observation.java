package com.medimitra.medicalrecords.domain;

import com.medimitra.common.core.Region;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A single test result. {@code refLow}/{@code refHigh} are nullable — not every test has a known
 * reference range, in which case {@code flag} is always {@code NORMAL}. {@code correct} never
 * overwrites in place — callers must snapshot the pre-correction state as a {@code RecordVersion}
 * first (see {@code ObservationService}'s Javadoc), then bump {@code version}. Pure domain object
 * — no Spring, JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record Observation(
        UUID id,
        UUID patientId,
        Region region,
        String testCode,
        String testName,
        BigDecimal value,
        String unit,
        BigDecimal refLow,
        BigDecimal refHigh,
        ObservationFlag flag,
        Instant observedAt,
        UUID sourceDocumentId,
        int version,
        Instant updatedAt) {

    public Observation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(testCode, "testCode");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(flag, "flag");
        Objects.requireNonNull(observedAt, "observedAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static Observation record(
            UUID id,
            UUID patientId,
            Region region,
            String testCode,
            String testName,
            BigDecimal value,
            String unit,
            BigDecimal refLow,
            BigDecimal refHigh,
            Instant observedAt,
            UUID sourceDocumentId,
            Instant now) {
        return new Observation(
                id, patientId, region, testCode, testName, value, unit, refLow, refHigh, computeFlag(value, refLow, refHigh), observedAt,
                sourceDocumentId, 1, now);
    }

    public Observation correct(BigDecimal newValue, Instant now) {
        return new Observation(
                id, patientId, region, testCode, testName, newValue, unit, refLow, refHigh, computeFlag(newValue, refLow, refHigh), observedAt,
                sourceDocumentId, version + 1, now);
    }

    private static ObservationFlag computeFlag(BigDecimal value, BigDecimal refLow, BigDecimal refHigh) {
        if (refLow != null && value.compareTo(refLow) < 0) {
            return ObservationFlag.LOW;
        }
        if (refHigh != null && value.compareTo(refHigh) > 0) {
            return ObservationFlag.HIGH;
        }
        return ObservationFlag.NORMAL;
    }
}
