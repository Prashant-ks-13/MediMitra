package com.medimitra.providerdirectory.api;

import jakarta.validation.constraints.NotBlank;

public record CreateClinicRequest(@NotBlank String name, @NotBlank String city, String address) {
}
