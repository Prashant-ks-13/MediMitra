package com.medimitra.medicalrecords.api;

import com.medimitra.medicalrecords.domain.Observation;
import com.medimitra.medicalrecords.domain.ObservationFlag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ObservationResponse(
        UUID id,
        UUID patientId,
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

    public static ObservationResponse from(Observation observation) {
        return new ObservationResponse(
                observation.id(), observation.patientId(), observation.testCode(), observation.testName(), observation.value(),
                observation.unit(), observation.refLow(), observation.refHigh(), observation.flag(), observation.observedAt(),
                observation.sourceDocumentId(), observation.version(), observation.updatedAt());
    }
}
