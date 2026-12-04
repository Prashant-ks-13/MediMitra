package com.medimitra.scheduling.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaAppointmentRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "appointment")
class AppointmentJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID slotId;

    @Column(nullable = false)
    private UUID holdId;

    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private UUID bookedBy;

    @Column(nullable = false)
    private String mode;

    private String preferredMethod;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private String status;

    private String cancelledReason;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected AppointmentJpaEntity() {
        // JPA
    }

    AppointmentJpaEntity(
            UUID id,
            UUID slotId,
            UUID holdId,
            UUID patientId,
            UUID bookedBy,
            String mode,
            String preferredMethod,
            String region,
            String status,
            String cancelledReason,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.slotId = slotId;
        this.holdId = holdId;
        this.patientId = patientId;
        this.bookedBy = bookedBy;
        this.mode = mode;
        this.preferredMethod = preferredMethod;
        this.region = region;
        this.status = status;
        this.cancelledReason = cancelledReason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getSlotId() {
        return slotId;
    }

    UUID getHoldId() {
        return holdId;
    }

    UUID getPatientId() {
        return patientId;
    }

    UUID getBookedBy() {
        return bookedBy;
    }

    String getMode() {
        return mode;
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

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
