package com.medimitra.scheduling.api;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record PublishSlotsRequest(@NotNull LocalDate weekStart) {
}
