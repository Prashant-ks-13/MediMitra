package com.medimitra.payment.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Package-private: nothing outside this package should ever touch a JPA entity directly — see
 * {@link JpaLedgerRepository}. {@code sequenceNo} is a separate DB-generated identity purely for
 * chain ordering — {@code id} is the entry's own business identity (a UUID, like every other
 * aggregate here), and UUIDs don't sort chronologically.
 */
@Entity
@Table(name = "ledger_entry")
class LedgerJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sequence_no")
    private Long sequenceNo;

    @Column(nullable = false, unique = true)
    private UUID entryId;

    @Column(nullable = false)
    private String account;

    @Column(nullable = false)
    private long debitMinor;

    @Column(nullable = false)
    private long creditMinor;

    @Column(nullable = false)
    private String currency;

    private UUID referenceId;

    private String referenceType;

    @Column(nullable = false)
    private String prevHash;

    @Column(nullable = false)
    private String hash;

    @Column(nullable = false)
    private Instant createdAt;

    protected LedgerJpaEntity() {
        // JPA
    }

    LedgerJpaEntity(
            UUID entryId, String account, long debitMinor, long creditMinor, String currency, UUID referenceId, String referenceType,
            String prevHash, String hash, Instant createdAt) {
        this.entryId = entryId;
        this.account = account;
        this.debitMinor = debitMinor;
        this.creditMinor = creditMinor;
        this.currency = currency;
        this.referenceId = referenceId;
        this.referenceType = referenceType;
        this.prevHash = prevHash;
        this.hash = hash;
        this.createdAt = createdAt;
    }

    UUID getEntryId() {
        return entryId;
    }

    String getAccount() {
        return account;
    }

    long getDebitMinor() {
        return debitMinor;
    }

    long getCreditMinor() {
        return creditMinor;
    }

    String getCurrency() {
        return currency;
    }

    UUID getReferenceId() {
        return referenceId;
    }

    String getReferenceType() {
        return referenceType;
    }

    String getPrevHash() {
        return prevHash;
    }

    String getHash() {
        return hash;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
