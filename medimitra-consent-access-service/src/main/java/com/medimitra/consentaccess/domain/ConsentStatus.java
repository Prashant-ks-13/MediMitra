package com.medimitra.consentaccess.domain;

/** A {@link Consent}'s stored lifecycle state. "Expired" is deliberately not a stored state — it's derived from {@code validUntil} at evaluation time. */
public enum ConsentStatus {
    ACTIVE,
    REVOKED
}
