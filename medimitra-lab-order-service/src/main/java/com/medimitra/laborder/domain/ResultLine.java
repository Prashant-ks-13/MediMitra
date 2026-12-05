package com.medimitra.laborder.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * One published test result. {@code observationId} is pre-minted by {@code ResultPublishingService}
 * before this is ever constructed — the same id Medical Records will use for the observation it
 * saves, carried in {@code lab_result.published}'s {@code observationIds}. On {@code amend}, a
 * corrected line reuses the original {@code observationId} for the same {@code testCode} (same
 * identity, corrected value) rather than minting a new one — same intent as README section 11.9's
 * {@code Observation.correct()}, without needing that service's full memento/version machinery here.
 */
public record ResultLine(UUID observationId, String testCode, double value, String unit, String referenceRange, ResultFlag flag) {

    public ResultLine {
        Objects.requireNonNull(observationId, "observationId");
        Objects.requireNonNull(testCode, "testCode");
        Objects.requireNonNull(flag, "flag");
    }
}
