package com.medimitra.payment.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaPaymentRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "payment")
class PaymentJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String bookingType;

    @Column(nullable = false)
    private UUID bookingId;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false)
    private String currency;

    @Column(nullable = false)
    private long capturedMinor;

    @Column(nullable = false)
    private long refundedMinor;

    @Column(nullable = false)
    private String provider;

    private String providerPaymentId;

    @Column(nullable = false)
    private String status;

    private String failureReason;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private long version;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected PaymentJpaEntity() {
        // JPA
    }

    PaymentJpaEntity(
            UUID id,
            String bookingType,
            UUID bookingId,
            long amountMinor,
            String currency,
            long capturedMinor,
            long refundedMinor,
            String provider,
            String providerPaymentId,
            String status,
            String failureReason,
            String region,
            long version,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.bookingType = bookingType;
        this.bookingId = bookingId;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.capturedMinor = capturedMinor;
        this.refundedMinor = refundedMinor;
        this.provider = provider;
        this.providerPaymentId = providerPaymentId;
        this.status = status;
        this.failureReason = failureReason;
        this.region = region;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    UUID getId() {
        return id;
    }

    String getBookingType() {
        return bookingType;
    }

    UUID getBookingId() {
        return bookingId;
    }

    long getAmountMinor() {
        return amountMinor;
    }

    String getCurrency() {
        return currency;
    }

    long getCapturedMinor() {
        return capturedMinor;
    }

    long getRefundedMinor() {
        return refundedMinor;
    }

    String getProvider() {
        return provider;
    }

    String getProviderPaymentId() {
        return providerPaymentId;
    }

    String getStatus() {
        return status;
    }

    String getFailureReason() {
        return failureReason;
    }

    String getRegion() {
        return region;
    }

    long getVersion() {
        return version;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
