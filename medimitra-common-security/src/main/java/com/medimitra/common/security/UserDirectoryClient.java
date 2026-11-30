package com.medimitra.common.security;

import com.medimitra.common.contracts.event.UserRole;
import java.util.Optional;
import java.util.UUID;

/** Port to Identity &amp; Access's {@code GET /users/by-email} (README section 6) — confirms an account exists before another service references its user id. */
public interface UserDirectoryClient {

    Optional<Found> findByEmail(String email);

    record Found(UUID userId, UserRole role) {
    }
}
