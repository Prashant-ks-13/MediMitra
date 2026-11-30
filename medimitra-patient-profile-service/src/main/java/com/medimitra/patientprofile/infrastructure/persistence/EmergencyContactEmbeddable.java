package com.medimitra.patientprofile.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Package-private: embedded in {@link SafetyInfoJpaEntity}'s emergency-contact collection table only. */
@Embeddable
class EmergencyContactEmbeddable {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String relationship;

    @Column(nullable = false)
    private String phone;

    protected EmergencyContactEmbeddable() {
        // JPA
    }

    EmergencyContactEmbeddable(String name, String relationship, String phone) {
        this.name = name;
        this.relationship = relationship;
        this.phone = phone;
    }

    String getName() {
        return name;
    }

    String getRelationship() {
        return relationship;
    }

    String getPhone() {
        return phone;
    }
}
