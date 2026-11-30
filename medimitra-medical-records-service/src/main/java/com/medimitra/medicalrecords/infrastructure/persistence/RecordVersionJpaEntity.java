package com.medimitra.medicalrecords.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaRecordVersionRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "record_version")
class RecordVersionJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String entityType;

    @Column(nullable = false)
    private UUID entityId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String snapshotJson;

    @Column(nullable = false)
    private String contentHash;

    @Column(nullable = false)
    private UUID changedBy;

    private String reason;

    @Column(nullable = false)
    private Instant changedAt;

    protected RecordVersionJpaEntity() {
        // JPA
    }

    RecordVersionJpaEntity(
            UUID id, String entityType, UUID entityId, String snapshotJson, String contentHash, UUID changedBy, String reason, Instant changedAt) {
        this.id = id;
        this.entityType = entityType;
        this.entityId = entityId;
        this.snapshotJson = snapshotJson;
        this.contentHash = contentHash;
        this.changedBy = changedBy;
        this.reason = reason;
        this.changedAt = changedAt;
    }

    UUID getId() {
        return id;
    }

    String getEntityType() {
        return entityType;
    }

    UUID getEntityId() {
        return entityId;
    }

    String getSnapshotJson() {
        return snapshotJson;
    }

    String getContentHash() {
        return contentHash;
    }

    UUID getChangedBy() {
        return changedBy;
    }

    String getReason() {
        return reason;
    }

    Instant getChangedAt() {
        return changedAt;
    }
}
