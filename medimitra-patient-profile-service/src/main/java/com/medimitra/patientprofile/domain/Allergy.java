package com.medimitra.patientprofile.domain;

import java.util.Objects;

public record Allergy(String substance, AllergySeverity severity, String reactionNote) {

    public Allergy {
        Objects.requireNonNull(substance, "substance");
        Objects.requireNonNull(severity, "severity");
    }
}
