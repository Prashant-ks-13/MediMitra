package com.medimitra.patientprofile.api;

import com.medimitra.patientprofile.domain.Allergy;
import com.medimitra.patientprofile.domain.AllergySeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AllergyDto(@NotBlank String substance, @NotNull AllergySeverity severity, String reactionNote) {

    public static AllergyDto from(Allergy allergy) {
        return new AllergyDto(allergy.substance(), allergy.severity(), allergy.reactionNote());
    }

    public Allergy toDomain() {
        return new Allergy(substance, severity, reactionNote);
    }
}
