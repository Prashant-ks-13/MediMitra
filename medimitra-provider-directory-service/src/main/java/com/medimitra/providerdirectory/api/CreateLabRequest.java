package com.medimitra.providerdirectory.api;

import jakarta.validation.constraints.NotBlank;

public record CreateLabRequest(@NotBlank String name, @NotBlank String city, String address, String accreditation, boolean homeCollection) {
}
