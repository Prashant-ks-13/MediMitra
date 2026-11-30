package com.medimitra.medicalrecords.domain;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record Prescription(UUID id, List<PrescriptionItem> items) {

    public Prescription {
        Objects.requireNonNull(id, "id");
        items = items == null ? List.of() : List.copyOf(items);
    }
}
