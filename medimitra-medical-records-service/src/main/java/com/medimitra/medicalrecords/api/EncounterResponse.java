package com.medimitra.medicalrecords.api;

import com.medimitra.medicalrecords.domain.Encounter;
import com.medimitra.medicalrecords.domain.EncounterSource;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record EncounterResponse(
        UUID id,
        UUID patientId,
        UUID doctorId,
        UUID appointmentId,
        Instant visitAt,
        String chiefComplaint,
        String doctorNotes,
        EncounterSource source,
        List<PrescriptionResponse> prescriptions,
        Instant createdAt) {

    public static EncounterResponse from(Encounter encounter) {
        return new EncounterResponse(
                encounter.id(), encounter.patientId(), encounter.doctorId(), encounter.appointmentId(), encounter.visitAt(),
                encounter.chiefComplaint(), encounter.doctorNotes(), encounter.source(),
                encounter.prescriptions().stream().map(PrescriptionResponse::from).toList(), encounter.createdAt());
    }
}
