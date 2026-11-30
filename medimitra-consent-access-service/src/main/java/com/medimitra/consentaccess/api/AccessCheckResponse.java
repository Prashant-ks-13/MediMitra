package com.medimitra.consentaccess.api;

/** Must stay exactly {@code {"allowed": boolean}} — this is the wire contract {@code common-security}'s already-built RestConsentClient parses. */
public record AccessCheckResponse(boolean allowed) {
}
