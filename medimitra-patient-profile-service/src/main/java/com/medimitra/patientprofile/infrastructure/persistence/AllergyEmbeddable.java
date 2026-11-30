package com.medimitra.patientprofile.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Package-private: embedded in {@link SafetyInfoJpaEntity}'s allergy collection table only. */
@Embeddable
class AllergyEmbeddable {

    @Column(nullable = false)
    private String substance;

    @Column(nullable = false)
    private String severity;

    private String reactionNote;

    protected AllergyEmbeddable() {
        // JPA
    }

    AllergyEmbeddable(String substance, String severity, String reactionNote) {
        this.substance = substance;
        this.severity = severity;
        this.reactionNote = reactionNote;
    }

    String getSubstance() {
        return substance;
    }

    String getSeverity() {
        return severity;
    }

    String getReactionNote() {
        return reactionNote;
    }
}
