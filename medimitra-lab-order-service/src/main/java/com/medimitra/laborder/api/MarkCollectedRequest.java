package com.medimitra.laborder.api;

import jakarta.validation.constraints.NotBlank;

public record MarkCollectedRequest(@NotBlank String sampleBarcode) {
}
