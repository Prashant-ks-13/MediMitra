package com.medimitra.scheduling.api;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ConfirmAppointmentRequest(@NotNull UUID paymentId) {
}
