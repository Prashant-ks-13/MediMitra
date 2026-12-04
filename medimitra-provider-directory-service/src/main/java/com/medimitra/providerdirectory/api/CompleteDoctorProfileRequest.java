package com.medimitra.providerdirectory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Set;
import java.util.UUID;

/** {@code consultationFeeMinor}/{@code consultationFeeCurrency} are both optional, but must be given together — see {@link DoctorController}. */
public record CompleteDoctorProfileRequest(
        @NotBlank String licenceNumber,
        @NotNull Set<String> specialties,
        @NotNull Set<UUID> clinicIds,
        @NotNull Set<String> languages,
        Long consultationFeeMinor,
        String consultationFeeCurrency) {
}
