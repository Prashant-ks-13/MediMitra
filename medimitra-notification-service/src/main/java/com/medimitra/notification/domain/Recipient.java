package com.medimitra.notification.domain;

import com.medimitra.common.core.Region;
import java.util.Objects;
import java.util.UUID;

/** A resolved, addressable user — {@code email} is the only contact field that actually exists anywhere in the system today (no phone number is modeled on any account yet). */
public record Recipient(UUID userId, String email, Region region) {

    public Recipient {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(region, "region");
    }
}
