package com.medimitra.laborder.api;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ConfirmLabOrderRequest(@NotNull UUID paymentId) {
}
