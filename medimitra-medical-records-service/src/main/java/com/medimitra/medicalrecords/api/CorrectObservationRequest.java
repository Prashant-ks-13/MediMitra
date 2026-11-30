package com.medimitra.medicalrecords.api;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CorrectObservationRequest(@NotNull BigDecimal newValue, String reason) {
}
