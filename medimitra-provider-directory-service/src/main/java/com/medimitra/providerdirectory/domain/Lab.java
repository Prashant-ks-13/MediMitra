package com.medimitra.providerdirectory.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Admin-created only for v1 (README section 11.8) — unlike {@link Doctor}, there is no
 * {@code LAB_STAFF}-driven {@code user.registered} onboarding flow yet, even though
 * {@code LAB_STAFF} is a real Identity &amp; Access role; a deliberate simplification, not
 * silently dropped. {@code resultSigningKey} is the lab's public key, base64-encoded (X.509
 * {@code SubjectPublicKeyInfo} DER) — nullable since it's only set when the lab actually onboards
 * one; Lab Order's {@code ResultSignatureVerifier} is the real consumer, same deferred-then-added
 * pattern as {@code Doctor.consultationFee}.
 */
public record Lab(
        UUID id, String name, String city, String address, String accreditation, boolean homeCollection, String resultSigningKey,
        Instant createdAt) {

    public Lab {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(city, "city");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Lab create(
            UUID id, String name, String city, String address, String accreditation, boolean homeCollection, String resultSigningKey,
            Instant now) {
        return new Lab(id, name, city, address, accreditation, homeCollection, resultSigningKey, now);
    }
}
