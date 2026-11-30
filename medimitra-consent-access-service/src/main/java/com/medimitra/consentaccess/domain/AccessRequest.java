package com.medimitra.consentaccess.domain;

import java.time.Instant;
import java.util.UUID;

/** What {@code GET /access/check} is actually asking: may {@code actorId} do {@code action} on {@code patientId}'s data, right now? */
public record AccessRequest(UUID actorId, UUID patientId, ConsentAction action, Instant now) {
}
