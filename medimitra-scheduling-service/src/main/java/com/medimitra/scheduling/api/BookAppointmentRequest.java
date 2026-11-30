package com.medimitra.scheduling.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record BookAppointmentRequest(@NotNull UUID patientId, @NotNull UUID slotId, @NotBlank String mode) {
}
