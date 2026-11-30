package com.medimitra.medicalrecords.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RecordObservationRequest(
        @NotBlank String testCode,
        String testName,
        @NotNull BigDecimal value,
        String unit,
        BigDecimal refLow,
        BigDecimal refHigh,
        @NotNull Instant observedAt,
        UUID sourceDocumentId) {
}
