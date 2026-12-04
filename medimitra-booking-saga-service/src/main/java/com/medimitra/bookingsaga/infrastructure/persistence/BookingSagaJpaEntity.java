package com.medimitra.bookingsaga.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaSagaRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "booking_saga")
class BookingSagaJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID appointmentId;

    @Column(nullable = false)
    private UUID paymentId;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false)
    private String currency;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private String status;

    private String failureReason;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected BookingSagaJpaEntity() {
        // JPA
    }

    BookingSagaJpaEntity(
            UUID id,
            UUID appointmentId,
            UUID paymentId,
            long amountMinor,
            String currency,
            String region,
            String status,
            String failureReason,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.appointmentId = appointmentId;
        this.paymentId = paymentId;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.region = region;
        this.status = status;
        this.failureReason = failureReason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getAppointmentId() {
        return appointmentId;
    }

    UUID getPaymentId() {
        return paymentId;
    }

    long getAmountMinor() {
        return amountMinor;
    }

    String getCurrency() {
        return currency;
    }

    String getRegion() {
        return region;
    }

    String getStatus() {
        return status;
    }

    String getFailureReason() {
        return failureReason;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
