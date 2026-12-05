package com.medimitra.laborder.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

/** Package-private: embedded in {@link LabOrderJpaEntity}'s results collection table only. */
@Embeddable
class ResultLineEmbeddable {

    @Column(nullable = false)
    private UUID observationId;

    @Column(nullable = false)
    private String testCode;

    /** Named explicitly — {@code value} is a reserved word in H2's SQL grammar and breaks DDL generation if left to the default column name. */
    @Column(name = "result_value", nullable = false)
    private double value;

    private String unit;

    private String referenceRange;

    @Column(nullable = false)
    private String flag;

    protected ResultLineEmbeddable() {
        // JPA
    }

    ResultLineEmbeddable(UUID observationId, String testCode, double value, String unit, String referenceRange, String flag) {
        this.observationId = observationId;
        this.testCode = testCode;
        this.value = value;
        this.unit = unit;
        this.referenceRange = referenceRange;
        this.flag = flag;
    }

    UUID getObservationId() {
        return observationId;
    }

    String getTestCode() {
        return testCode;
    }

    double getValue() {
        return value;
    }

    String getUnit() {
        return unit;
    }

    String getReferenceRange() {
        return referenceRange;
    }

    String getFlag() {
        return flag;
    }
}
