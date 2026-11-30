package com.medimitra.scheduling.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaSlotRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "slot")
class SlotJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID doctorId;

    @Column(nullable = false)
    private Instant startAt;

    @Column(nullable = false)
    private Instant endAt;

    @Column(nullable = false)
    private String status;

    private UUID holdId;

    private Instant heldUntil;

    @Column(nullable = false)
    private long version;

    protected SlotJpaEntity() {
        // JPA
    }

    SlotJpaEntity(UUID id, UUID doctorId, Instant startAt, Instant endAt, String status, UUID holdId, Instant heldUntil, long version) {
        this.id = id;
        this.doctorId = doctorId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.status = status;
        this.holdId = holdId;
        this.heldUntil = heldUntil;
        this.version = version;
    }

    UUID getId() {
        return id;
    }

    UUID getDoctorId() {
        return doctorId;
    }

    Instant getStartAt() {
        return startAt;
    }

    Instant getEndAt() {
        return endAt;
    }

    String getStatus() {
        return status;
    }

    UUID getHoldId() {
        return holdId;
    }

    Instant getHeldUntil() {
        return heldUntil;
    }

    long getVersion() {
        return version;
    }
}
