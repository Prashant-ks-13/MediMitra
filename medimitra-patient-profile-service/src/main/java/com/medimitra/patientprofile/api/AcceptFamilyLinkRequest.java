package com.medimitra.patientprofile.api;

import jakarta.validation.constraints.NotBlank;

public record AcceptFamilyLinkRequest(@NotBlank String token) {
}
