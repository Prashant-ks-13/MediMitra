package com.medimitra.medicalrecords.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

/**
 * Package-private: embedded in {@link EncounterJpaEntity}'s prescription-item collection table only.
 * Flattened on purpose — {@code prescriptionId} groups rows back into separate {@code Prescription}s
 * on load, rather than mapping a nested collection-of-collections (an encounter has zero or more
 * prescriptions, each with zero or more items; JPA can model that nesting directly, but flattening
 * with a grouping id is far simpler and this table is never queried on its own).
 */
@Embeddable
class PrescriptionItemEmbeddable {

    @Column(nullable = false)
    private UUID prescriptionId;

    @Column(nullable = false)
    private String medicine;

    @Column(nullable = false)
    private String dosage;

    @Column(nullable = false)
    private String frequency;

    private int durationDays;

    protected PrescriptionItemEmbeddable() {
        // JPA
    }

    PrescriptionItemEmbeddable(UUID prescriptionId, String medicine, String dosage, String frequency, int durationDays) {
        this.prescriptionId = prescriptionId;
        this.medicine = medicine;
        this.dosage = dosage;
        this.frequency = frequency;
        this.durationDays = durationDays;
    }

    UUID getPrescriptionId() {
        return prescriptionId;
    }

    String getMedicine() {
        return medicine;
    }

    String getDosage() {
        return dosage;
    }

    String getFrequency() {
        return frequency;
    }

    int getDurationDays() {
        return durationDays;
    }
}
