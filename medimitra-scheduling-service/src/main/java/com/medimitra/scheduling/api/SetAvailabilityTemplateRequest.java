package com.medimitra.scheduling.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record SetAvailabilityTemplateRequest(@Valid @NotEmpty List<WeeklyWindowDto> windows, @Positive int slotMinutes, @NotBlank String zone) {
}
