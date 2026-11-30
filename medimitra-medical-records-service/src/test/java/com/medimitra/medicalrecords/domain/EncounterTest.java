package com.medimitra.medicalrecords.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EncounterTest {

    @Test
    void recordCapturesEverySuppliedFieldAsIs() {
        UUID id = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        Instant visitAt = Instant.parse("2026-01-01T09:00:00Z");
        Instant now = Instant.parse("2026-01-01T09:05:00Z");
        Prescription prescription = new Prescription(UUID.randomUUID(), List.of(new PrescriptionItem("Metformin", "500mg", "twice daily", 30)));

        Encounter encounter = Encounter.record(
                id, patientId, doctorId, appointmentId, Region.IN, visitAt, "fatigue", "stable, continue medication", EncounterSource.VISIT,
                List.of(prescription), now);

        assertEquals(id, encounter.id());
        assertEquals(patientId, encounter.patientId());
        assertEquals(doctorId, encounter.doctorId());
        assertEquals(appointmentId, encounter.appointmentId());
        assertEquals(visitAt, encounter.visitAt());
        assertEquals(EncounterSource.VISIT, encounter.source());
        assertEquals(now, encounter.createdAt());
        assertEquals(List.of(prescription), encounter.prescriptions());
    }

    @Test
    void allowsNoAppointmentIdForAManualEntry() {
        Encounter encounter = Encounter.record(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, Region.EU, Instant.now(), null, "backfilled from paper chart",
                EncounterSource.MANUAL, List.of(), Instant.now());

        assertEquals(EncounterSource.MANUAL, encounter.source());
        assertTrue(encounter.prescriptions().isEmpty());
    }
}
