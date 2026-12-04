package com.medimitra.laborder.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** {@code preferredMethod} is optional, same reasoning as Scheduling's {@code BookAppointmentRequest}. */
public record BookLabOrderRequest(
        @NotNull UUID patientId,
        @NotNull UUID labId,
        @NotEmpty List<String> testCodes,
        @NotBlank String collectionType,
        Instant collectionAt,
        String preferredMethod) {
}
