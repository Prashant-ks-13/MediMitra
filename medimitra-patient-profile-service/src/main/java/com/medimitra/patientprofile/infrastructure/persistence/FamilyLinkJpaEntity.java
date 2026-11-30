package com.medimitra.patientprofile.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaFamilyLinkRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "family_link")
class FamilyLinkJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID patientId;

    private UUID caregiverUserId;

    @Column(nullable = false)
    private String contactEmail;

    @Column(nullable = false)
    private String relationship;

    @Column(nullable = false)
    private String status;

    @Column(unique = true)
    private String invitationTokenHash;

    private Instant invitationExpiresAt;

    @Column(nullable = false)
    private Instant invitedAt;

    private Instant respondedAt;

    protected FamilyLinkJpaEntity() {
        // JPA
    }

    FamilyLinkJpaEntity(
            UUID id,
            UUID patientId,
            UUID caregiverUserId,
            String contactEmail,
            String relationship,
            String status,
            String invitationTokenHash,
            Instant invitationExpiresAt,
            Instant invitedAt,
            Instant respondedAt) {
        this.id = id;
        this.patientId = patientId;
        this.caregiverUserId = caregiverUserId;
        this.contactEmail = contactEmail;
        this.relationship = relationship;
        this.status = status;
        this.invitationTokenHash = invitationTokenHash;
        this.invitationExpiresAt = invitationExpiresAt;
        this.invitedAt = invitedAt;
        this.respondedAt = respondedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getPatientId() {
        return patientId;
    }

    UUID getCaregiverUserId() {
        return caregiverUserId;
    }

    String getContactEmail() {
        return contactEmail;
    }

    String getRelationship() {
        return relationship;
    }

    String getStatus() {
        return status;
    }

    String getInvitationTokenHash() {
        return invitationTokenHash;
    }

    Instant getInvitationExpiresAt() {
        return invitationExpiresAt;
    }

    Instant getInvitedAt() {
        return invitedAt;
    }

    Instant getRespondedAt() {
        return respondedAt;
    }
}
