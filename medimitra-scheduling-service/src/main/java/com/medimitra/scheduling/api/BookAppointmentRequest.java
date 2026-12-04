package com.medimitra.scheduling.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** {@code preferredMethod} is optional — Scheduling doesn't validate it against Payment's {@code PaymentMethod} enum (bounded-context isolation); omit it to let the saga orchestrator fall back to its own placeholder. */
public record BookAppointmentRequest(@NotNull UUID patientId, @NotNull UUID slotId, @NotBlank String mode, String preferredMethod) {
}
