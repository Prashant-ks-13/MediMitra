package com.medimitra.providerdirectory.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A place a {@link Doctor} practices at — its own aggregate (README section 11.8's
 * {@code List<ClinicId> clinics} on {@code Doctor}) since multiple doctors can share one clinic.
 * Admin-managed only for v1 (README section 10.x: doctor self-service clinic creation deferred).
 * {@code city} exists specifically so search (a later branch) can filter doctors by location
 * without Provider Directory itself needing a separate geo index.
 */
public record Clinic(UUID id, String name, String city, String address, Instant createdAt) {

    public Clinic {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(city, "city");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Clinic create(UUID id, String name, String city, String address, Instant now) {
        return new Clinic(id, name, city, address, now);
    }
}
