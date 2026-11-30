package com.medimitra.medicalrecords.domain;

import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A single visit's notes and prescriptions. {@code appointmentId} is nullable — not every
 * encounter originates from a scheduled appointment (e.g. {@code MANUAL} source, a walk-in).
 * {@code region} is captured once at creation from the recording doctor's own token, the same
 * pattern used for {@code Consent}'s region (see that class's Javadoc for why). Pure domain object
 * — no Spring, JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record Encounter(
        UUID id,
        UUID patientId,
        UUID doctorId,
        UUID appointmentId,
        Region region,
        Instant visitAt,
        String chiefComplaint,
        String doctorNotes,
        EncounterSource source,
        List<Prescription> prescriptions,
        Instant createdAt) {

    public Encounter {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(doctorId, "doctorId");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(visitAt, "visitAt");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(createdAt, "createdAt");
        prescriptions = prescriptions == null ? List.of() : List.copyOf(prescriptions);
    }

    public static Encounter record(
            UUID id,
            UUID patientId,
            UUID doctorId,
            UUID appointmentId,
            Region region,
            Instant visitAt,
            String chiefComplaint,
            String doctorNotes,
            EncounterSource source,
            List<Prescription> prescriptions,
            Instant now) {
        return new Encounter(id, patientId, doctorId, appointmentId, region, visitAt, chiefComplaint, doctorNotes, source, prescriptions, now);
    }
}
