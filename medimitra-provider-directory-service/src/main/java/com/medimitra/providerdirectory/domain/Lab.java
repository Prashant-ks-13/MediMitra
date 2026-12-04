package com.medimitra.providerdirectory.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Admin-created only for v1 (README section 11.8) — unlike {@link Doctor}, there is no
 * {@code LAB_STAFF}-driven {@code user.registered} onboarding flow yet, even though
 * {@code LAB_STAFF} is a real Identity &amp; Access role; a deliberate simplification, not
 * silently dropped. {@code resultSigningKey} from the LLD's class diagram is omitted entirely —
 * it exists to let Lab Order verify signed results later, and Lab Order doesn't exist yet, so
 * there is nothing that could set or use it meaningfully today.
 */
public record Lab(UUID id, String name, String city, String address, String accreditation, boolean homeCollection, Instant createdAt) {

    public Lab {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(city, "city");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Lab create(UUID id, String name, String city, String address, String accreditation, boolean homeCollection, Instant now) {
        return new Lab(id, name, city, address, accreditation, homeCollection, now);
    }
}
