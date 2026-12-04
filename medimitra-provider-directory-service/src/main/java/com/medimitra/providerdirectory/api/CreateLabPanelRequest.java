package com.medimitra.providerdirectory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import java.util.UUID;

public record CreateLabPanelRequest(
        @NotNull UUID labId,
        @NotBlank String code,
        @NotBlank String name,
        @NotEmpty List<String> testCodes,
        @PositiveOrZero long discountMinor,
        @NotBlank String currency) {
}
