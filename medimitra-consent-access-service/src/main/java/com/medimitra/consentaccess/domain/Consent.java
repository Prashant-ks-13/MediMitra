package com.medimitra.consentaccess.domain;

import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * {@code patientId} is Patient Profile's own aggregate id, not the patient's {@code userId} (README
 * section 9.1 ERD) — resolving who owns a given {@code patientId} is the whole reason this service
 * depends on {@code common-security}'s {@code PatientOwnershipClient}. {@code region} is captured at
 * grant time from the granting patient's own token (always correct, since v1 only lets a patient
 * grant their own consent) and reused as-is on every later lifecycle event for this consent — never
 * re-derived from whoever happens to be acting (e.g. a cross-region caregiver revoking access),
 * since the patient's home region doesn't change. Pure domain object — no Spring, JPA or Kafka
 * imports, enforced by {@code LayeredArchitectureTest}.
 */
public record Consent(
        UUID id,
        UUID patientId,
        Region region,
        UUID granteeId,
        GranteeType granteeType,
        Set<DataScope> scopes,
        Set<ConsentAction> actions,
        String purpose,
        Instant validUntil,
        ConsentStatus status,
        Instant grantedAt,
        Instant updatedAt) {

    public Consent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(granteeId, "granteeId");
        Objects.requireNonNull(granteeType, "granteeType");
        Objects.requireNonNull(purpose, "purpose");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(grantedAt, "grantedAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
        actions = actions == null ? Set.of() : Set.copyOf(actions);
    }

    public static Consent grant(
            UUID id,
            UUID patientId,
            Region region,
            UUID granteeId,
            GranteeType granteeType,
            Set<DataScope> scopes,
            Set<ConsentAction> actions,
            String purpose,
            Instant validUntil,
            Instant now) {
        return new Consent(id, patientId, region, granteeId, granteeType, scopes, actions, purpose, validUntil, ConsentStatus.ACTIVE, now, now);
    }

    public Consent revoke(Instant now) {
        return new Consent(id, patientId, region, granteeId, granteeType, scopes, actions, purpose, validUntil, ConsentStatus.REVOKED, grantedAt, now);
    }

    public boolean isRevoked() {
        return status == ConsentStatus.REVOKED;
    }

    public boolean isActive(Instant now) {
        return status == ConsentStatus.ACTIVE && (validUntil == null || !validUntil.isBefore(now));
    }

    public boolean covers(ConsentAction action, Instant now) {
        return isActive(now) && actions.contains(action);
    }
}
