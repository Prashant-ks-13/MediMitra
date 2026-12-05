package com.medimitra.laborder.api;

import jakarta.validation.constraints.NotBlank;

public record RejectSampleRequest(@NotBlank String reason) {
}
