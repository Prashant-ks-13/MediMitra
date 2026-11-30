package com.medimitra.patientprofile.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Package-private: nothing outside this package should ever touch a JPA entity directly —
 * {@link JpaSafetyInfoRepository} is the one adapter that maps to/from the domain. {@code patientId}
 * is the primary key itself — this is a one-to-one child of {@code Patient}, not its own aggregate
 * with an independent id (see the domain {@code SafetyInfo}'s Javadoc).
 */
@Entity
@Table(name = "safety_info")
class SafetyInfoJpaEntity {

    @Id
    private UUID patientId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "safety_info_allergy", joinColumns = @JoinColumn(name = "patient_id"))
    private List<AllergyEmbeddable> allergies = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "safety_info_emergency_contact", joinColumns = @JoinColumn(name = "patient_id"))
    private List<EmergencyContactEmbeddable> emergencyContacts = new ArrayList<>();

    @Column(nullable = false)
    private Instant updatedAt;

    protected SafetyInfoJpaEntity() {
        // JPA
    }

    SafetyInfoJpaEntity(
            UUID patientId, List<AllergyEmbeddable> allergies, List<EmergencyContactEmbeddable> emergencyContacts, Instant updatedAt) {
        this.patientId = patientId;
        this.allergies = new ArrayList<>(allergies);
        this.emergencyContacts = new ArrayList<>(emergencyContacts);
        this.updatedAt = updatedAt;
    }

    UUID getPatientId() {
        return patientId;
    }

    List<AllergyEmbeddable> getAllergies() {
        return allergies;
    }

    List<EmergencyContactEmbeddable> getEmergencyContacts() {
        return emergencyContacts;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
