package com.medimitra.medicalrecords.domain;

import java.util.Objects;

public record PrescriptionItem(String medicine, String dosage, String frequency, int durationDays) {

    public PrescriptionItem {
        Objects.requireNonNull(medicine, "medicine");
        Objects.requireNonNull(dosage, "dosage");
        Objects.requireNonNull(frequency, "frequency");
    }
}
