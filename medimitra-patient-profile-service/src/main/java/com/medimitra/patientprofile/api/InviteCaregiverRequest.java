package com.medimitra.patientprofile.api;

import com.medimitra.common.contracts.event.Relationship;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InviteCaregiverRequest(@NotBlank @Email String contactEmail, @NotNull Relationship relationship) {
}
