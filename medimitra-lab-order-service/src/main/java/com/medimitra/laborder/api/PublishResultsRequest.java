package com.medimitra.laborder.api;

import jakarta.validation.constraints.NotBlank;

public record PublishResultsRequest(@NotBlank String payloadJson, @NotBlank String signatureBase64) {
}
