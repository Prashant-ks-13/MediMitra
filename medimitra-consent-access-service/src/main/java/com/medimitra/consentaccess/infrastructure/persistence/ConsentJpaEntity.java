package com.medimitra.consentaccess.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaConsentRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "consent")
class ConsentJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private UUID granteeId;

    @Column(nullable = false)
    private String granteeType;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "consent_scope", joinColumns = @JoinColumn(name = "consent_id"))
    @Column(name = "scope")
    private List<String> scopes = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "consent_action", joinColumns = @JoinColumn(name = "consent_id"))
    @Column(name = "action")
    private List<String> actions = new ArrayList<>();

    @Column(nullable = false)
    private String purpose;

    private Instant validUntil;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Instant grantedAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ConsentJpaEntity() {
        // JPA
    }

    ConsentJpaEntity(
            UUID id,
            UUID patientId,
            String region,
            UUID granteeId,
            String granteeType,
            List<String> scopes,
            List<String> actions,
            String purpose,
            Instant validUntil,
            String status,
            Instant grantedAt,
            Instant updatedAt) {
        this.id = id;
        this.patientId = patientId;
        this.region = region;
        this.granteeId = granteeId;
        this.granteeType = granteeType;
        this.scopes = new ArrayList<>(scopes);
        this.actions = new ArrayList<>(actions);
        this.purpose = purpose;
        this.validUntil = validUntil;
        this.status = status;
        this.grantedAt = grantedAt;
        this.updatedAt = updatedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getPatientId() {
        return patientId;
    }

    String getRegion() {
        return region;
    }

    UUID getGranteeId() {
        return granteeId;
    }

    String getGranteeType() {
        return granteeType;
    }

    List<String> getScopes() {
        return scopes;
    }

    List<String> getActions() {
        return actions;
    }

    String getPurpose() {
        return purpose;
    }

    Instant getValidUntil() {
        return validUntil;
    }

    String getStatus() {
        return status;
    }

    Instant getGrantedAt() {
        return grantedAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
