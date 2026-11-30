package com.medimitra.medicalrecords.api;

import com.medimitra.medicalrecords.domain.Prescription;
import java.util.List;
import java.util.UUID;

public record PrescriptionResponse(UUID id, List<PrescriptionItemDto> items) {

    public static PrescriptionResponse from(Prescription prescription) {
        return new PrescriptionResponse(prescription.id(), prescription.items().stream().map(PrescriptionItemDto::from).toList());
    }
}
