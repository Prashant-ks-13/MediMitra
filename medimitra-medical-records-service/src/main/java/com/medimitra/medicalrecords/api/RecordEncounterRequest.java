package com.medimitra.medicalrecords.api;

import com.medimitra.medicalrecords.domain.EncounterSource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RecordEncounterRequest(
        @NotNull UUID doctorId,
        UUID appointmentId,
        @NotNull Instant visitAt,
        String chiefComplaint,
        String doctorNotes,
        @NotNull EncounterSource source,
        @Valid List<PrescriptionRequest> prescriptions) {
}
