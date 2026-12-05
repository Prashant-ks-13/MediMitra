package com.medimitra.laborder.infrastructure.persistence;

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

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaLabOrderRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "lab_order")
class LabOrderJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private UUID bookedBy;

    @Column(nullable = false)
    private UUID labId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "lab_order_item", joinColumns = @JoinColumn(name = "lab_order_id"))
    private List<LabOrderItemEmbeddable> items = new ArrayList<>();

    @Column(nullable = false)
    private String collectionType;

    private Instant collectionAt;

    @Column(nullable = false)
    private long priceSnapshotMinor;

    @Column(nullable = false)
    private String priceSnapshotCurrency;

    private String preferredMethod;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private String status;

    private String cancelledReason;

    private String sampleBarcode;

    private String rejectionReason;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "lab_order_result", joinColumns = @JoinColumn(name = "lab_order_id"))
    private List<ResultLineEmbeddable> results = new ArrayList<>();

    private String lastAmendmentReason;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected LabOrderJpaEntity() {
        // JPA
    }

    LabOrderJpaEntity(
            UUID id,
            UUID patientId,
            UUID bookedBy,
            UUID labId,
            List<LabOrderItemEmbeddable> items,
            String collectionType,
            Instant collectionAt,
            long priceSnapshotMinor,
            String priceSnapshotCurrency,
            String preferredMethod,
            String region,
            String status,
            String cancelledReason,
            String sampleBarcode,
            String rejectionReason,
            List<ResultLineEmbeddable> results,
            String lastAmendmentReason,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.patientId = patientId;
        this.bookedBy = bookedBy;
        this.labId = labId;
        this.items = new ArrayList<>(items);
        this.collectionType = collectionType;
        this.collectionAt = collectionAt;
        this.priceSnapshotMinor = priceSnapshotMinor;
        this.priceSnapshotCurrency = priceSnapshotCurrency;
        this.preferredMethod = preferredMethod;
        this.region = region;
        this.status = status;
        this.cancelledReason = cancelledReason;
        this.sampleBarcode = sampleBarcode;
        this.rejectionReason = rejectionReason;
        this.results = new ArrayList<>(results);
        this.lastAmendmentReason = lastAmendmentReason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getPatientId() {
        return patientId;
    }

    UUID getBookedBy() {
        return bookedBy;
    }

    UUID getLabId() {
        return labId;
    }

    List<LabOrderItemEmbeddable> getItems() {
        return items;
    }

    String getCollectionType() {
        return collectionType;
    }

    Instant getCollectionAt() {
        return collectionAt;
    }

    long getPriceSnapshotMinor() {
        return priceSnapshotMinor;
    }

    String getPriceSnapshotCurrency() {
        return priceSnapshotCurrency;
    }

    String getPreferredMethod() {
        return preferredMethod;
    }

    String getRegion() {
        return region;
    }

    String getStatus() {
        return status;
    }

    String getCancelledReason() {
        return cancelledReason;
    }

    String getSampleBarcode() {
        return sampleBarcode;
    }

    String getRejectionReason() {
        return rejectionReason;
    }

    List<ResultLineEmbeddable> getResults() {
        return results;
    }

    String getLastAmendmentReason() {
        return lastAmendmentReason;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
