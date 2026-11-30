package com.medimitra.patientprofile.domain;

import com.medimitra.common.contracts.event.Relationship;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * An invitation for a caregiver to access a {@link Patient}'s record, and — once accepted — the
 * resulting link itself. {@code caregiverUserId} is null until the invitee accepts; the invitation
 * token is never stored raw, only its hash and expiry (same shape as Identity &amp; Access's OTP
 * flow). Pure domain object — no Spring, JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record FamilyLink(
        UUID id,
        UUID patientId,
        UUID caregiverUserId,
        String contactEmail,
        Relationship relationship,
        FamilyLinkStatus status,
        String invitationTokenHash,
        Instant invitationExpiresAt,
        Instant invitedAt,
        Instant respondedAt) {

    public FamilyLink {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(contactEmail, "contactEmail");
        Objects.requireNonNull(relationship, "relationship");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(invitedAt, "invitedAt");
    }

    public static FamilyLink invited(
            UUID id, UUID patientId, String contactEmail, Relationship relationship, String invitationTokenHash,
            Instant invitationExpiresAt, Instant now) {
        return new FamilyLink(
                id, patientId, null, contactEmail, relationship, FamilyLinkStatus.PENDING, invitationTokenHash, invitationExpiresAt, now,
                null);
    }

    public FamilyLink accept(UUID acceptingUserId, Instant now) {
        return new FamilyLink(
                id, patientId, acceptingUserId, contactEmail, relationship, FamilyLinkStatus.ACCEPTED, null, null, invitedAt, now);
    }

    public FamilyLink remove(Instant now) {
        return new FamilyLink(
                id, patientId, caregiverUserId, contactEmail, relationship, FamilyLinkStatus.REMOVED, null, null, invitedAt, now);
    }

    public boolean isPending() {
        return status == FamilyLinkStatus.PENDING;
    }

    public boolean invitationExpired(Instant now) {
        return invitationExpiresAt == null || invitationExpiresAt.isBefore(now);
    }
}
