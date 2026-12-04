package com.medimitra.providerdirectory.api;

import jakarta.validation.constraints.NotBlank;

/** {@code resultSigningKey} is optional — a base64-encoded X.509 {@code SubjectPublicKeyInfo} DER, used by Lab Order's {@code ResultSignatureVerifier}. */
public record CreateLabRequest(
        @NotBlank String name, @NotBlank String city, String address, String accreditation, boolean homeCollection, String resultSigningKey) {
}
