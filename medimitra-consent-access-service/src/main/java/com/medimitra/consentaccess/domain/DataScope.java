package com.medimitra.consentaccess.domain;

/**
 * Which category of a patient's data a {@link Consent} covers. Stored for future use but not yet
 * part of the {@code /access/check} decision itself — no caller passes a scope today (see
 * {@code ConsentScopeRule}'s Javadoc), so this is intentionally richer than what's enforced in v1.
 */
public enum DataScope {
    DEMOGRAPHICS,
    RECORDS,
    OBSERVATIONS,
    DOCUMENTS,
    PRESCRIPTIONS,
    APPOINTMENTS
}
