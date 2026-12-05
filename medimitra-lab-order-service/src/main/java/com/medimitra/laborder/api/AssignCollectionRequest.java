package com.medimitra.laborder.api;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record AssignCollectionRequest(@NotNull Instant collectionAt) {
}
