package com.medimitra.laborder.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Package-private: embedded in {@link LabOrderJpaEntity}'s item collection table only. */
@Embeddable
class LabOrderItemEmbeddable {

    @Column(nullable = false)
    private String testCode;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false)
    private String currency;

    protected LabOrderItemEmbeddable() {
        // JPA
    }

    LabOrderItemEmbeddable(String testCode, String name, long amountMinor, String currency) {
        this.testCode = testCode;
        this.name = name;
        this.amountMinor = amountMinor;
        this.currency = currency;
    }

    String getTestCode() {
        return testCode;
    }

    String getName() {
        return name;
    }

    long getAmountMinor() {
        return amountMinor;
    }

    String getCurrency() {
        return currency;
    }
}
