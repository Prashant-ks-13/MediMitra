package com.medimitra.consentaccess.domain;

/** {@code reason} is for logging/explainability only — the wire contract ({@code RestConsentClient}) only ever sees {@code allowed}. */
public record AccessDecision(boolean allowed, String reason) {

    public static AccessDecision allow(String reason) {
        return new AccessDecision(true, reason);
    }

    public static AccessDecision deny(String reason) {
        return new AccessDecision(false, reason);
    }
}
