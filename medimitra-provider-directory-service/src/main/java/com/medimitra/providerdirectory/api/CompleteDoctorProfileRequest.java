package com.medimitra.providerdirectory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Set;
import java.util.UUID;

public record CompleteDoctorProfileRequest(
        @NotBlank String licenceNumber, @NotNull Set<String> specialties, @NotNull Set<UUID> clinicIds, @NotNull Set<String> languages) {
}
