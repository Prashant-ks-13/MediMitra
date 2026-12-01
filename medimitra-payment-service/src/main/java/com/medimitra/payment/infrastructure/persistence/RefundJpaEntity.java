package com.medimitra.payment.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaRefundRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "refund")
class RefundJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID paymentId;

    @Column(nullable = false)
    private String reasonRef;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false)
    private String status;

    private String providerRefundId;

    private String failureReason;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private long version;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected RefundJpaEntity() {
        // JPA
    }

    RefundJpaEntity(
            UUID id,
            UUID paymentId,
            String reasonRef,
            long amountMinor,
            String status,
            String providerRefundId,
            String failureReason,
            int attempts,
            long version,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.paymentId = paymentId;
        this.reasonRef = reasonRef;
        this.amountMinor = amountMinor;
        this.status = status;
        this.providerRefundId = providerRefundId;
        this.failureReason = failureReason;
        this.attempts = attempts;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getPaymentId() {
        return paymentId;
    }

    String getReasonRef() {
        return reasonRef;
    }

    long getAmountMinor() {
        return amountMinor;
    }

    String getStatus() {
        return status;
    }

    String getProviderRefundId() {
        return providerRefundId;
    }

    String getFailureReason() {
        return failureReason;
    }

    int getAttempts() {
        return attempts;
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
