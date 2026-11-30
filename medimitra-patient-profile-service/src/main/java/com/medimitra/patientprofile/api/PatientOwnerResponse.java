package com.medimitra.patientprofile.api;

import java.util.UUID;

/** Deliberately minimal: just the owning userId, since this is a cross-service lookup, not a self-profile read. */
public record PatientOwnerResponse(UUID userId) {
}
