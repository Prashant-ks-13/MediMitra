package com.medimitra.providerdirectory.api;

import jakarta.validation.constraints.NotBlank;

public record RejectDoctorRequest(@NotBlank String reason) {
}
