package com.medimitra.medicalrecords.api;

import com.medimitra.medicalrecords.domain.PrescriptionItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record PrescriptionItemDto(@NotBlank String medicine, @NotBlank String dosage, @NotBlank String frequency, @Positive int durationDays) {

    public static PrescriptionItemDto from(PrescriptionItem item) {
        return new PrescriptionItemDto(item.medicine(), item.dosage(), item.frequency(), item.durationDays());
    }

    public PrescriptionItem toDomain() {
        return new PrescriptionItem(medicine, dosage, frequency, durationDays);
    }
}
