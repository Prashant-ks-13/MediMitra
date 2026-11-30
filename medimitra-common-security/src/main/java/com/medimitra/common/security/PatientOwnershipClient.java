package com.medimitra.common.security;

import java.util.Optional;
import java.util.UUID;

/** Port to Patient Profile's {@code GET /patients/{id}/owner} (README section 6) — resolves a patientId to its owning userId, since the two ids are never the same. */
public interface PatientOwnershipClient {
    Optional<UUID> findOwnerUserId(UUID patientId);
}
