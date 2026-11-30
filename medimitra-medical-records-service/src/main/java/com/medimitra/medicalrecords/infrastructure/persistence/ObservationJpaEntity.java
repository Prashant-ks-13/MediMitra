package com.medimitra.medicalrecords.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaObservationRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "observation")
class ObservationJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private String testCode;

    private String testName;

    @Column(name = "observation_value", nullable = false)
    private BigDecimal value;

    private String unit;

    private BigDecimal refLow;

    private BigDecimal refHigh;

    @Column(nullable = false)
    private String flag;

    @Column(nullable = false)
    private Instant observedAt;

    private UUID sourceDocumentId;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ObservationJpaEntity() {
        // JPA
    }

    ObservationJpaEntity(
            UUID id,
            UUID patientId,
            String region,
            String testCode,
            String testName,
            BigDecimal value,
            String unit,
            BigDecimal refLow,
            BigDecimal refHigh,
            String flag,
            Instant observedAt,
            UUID sourceDocumentId,
            int version,
            Instant updatedAt) {
        this.id = id;
        this.patientId = patientId;
        this.region = region;
        this.testCode = testCode;
        this.testName = testName;
        this.value = value;
        this.unit = unit;
        this.refLow = refLow;
        this.refHigh = refHigh;
        this.flag = flag;
        this.observedAt = observedAt;
        this.sourceDocumentId = sourceDocumentId;
        this.version = version;
        this.updatedAt = updatedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getPatientId() {
        return patientId;
    }

    String getRegion() {
        return region;
    }

    String getTestCode() {
        return testCode;
    }

    String getTestName() {
        return testName;
    }

    BigDecimal getValue() {
        return value;
    }

    String getUnit() {
        return unit;
    }

    BigDecimal getRefLow() {
        return refLow;
    }

    BigDecimal getRefHigh() {
        return refHigh;
    }

    String getFlag() {
        return flag;
    }

    Instant getObservedAt() {
        return observedAt;
    }

    UUID getSourceDocumentId() {
        return sourceDocumentId;
    }

    int getVersion() {
        return version;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
