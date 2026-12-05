package com.medimitra.laborder.api;

import jakarta.validation.constraints.NotBlank;

public record AmendResultsRequest(@NotBlank String payloadJson, @NotBlank String signatureBase64, @NotBlank String reason) {
}
