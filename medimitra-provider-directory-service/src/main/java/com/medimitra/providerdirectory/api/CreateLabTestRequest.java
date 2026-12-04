package com.medimitra.providerdirectory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record CreateLabTestRequest(@NotNull UUID labId, @NotBlank String code, @NotBlank String name, @Positive long amountMinor, @NotBlank String currency) {
}
