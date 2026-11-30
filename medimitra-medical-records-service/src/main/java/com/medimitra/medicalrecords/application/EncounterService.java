package com.medimitra.medicalrecords.application;

import com.medimitra.common.contracts.event.RecordCreatedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.RequiresConsent;
import com.medimitra.medicalrecords.application.port.EncounterRepository;
import com.medimitra.medicalrecords.domain.Encounter;
import com.medimitra.medicalrecords.domain.EncounterSource;
import com.medimitra.medicalrecords.domain.Prescription;
import com.medimitra.medicalrecords.domain.PrescriptionItem;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code POST /records/{patientId}/encounters}. Authorization is delegated entirely to
 * {@code @RequiresConsent} — unlike Patient Profile/Consent & Access, this service never resolves
 * "is the caller the patient" itself; it defers to Consent &amp; Access's {@code /access/check} for
 * every call, since a doctor recording a visit is never the patient themselves (section 3.1 zero trust).
 */
public class EncounterService {

    private final EncounterRepository repository;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public EncounterService(EncounterRepository repository, EventPublisher eventPublisher, ClockProvider clockProvider, IdGenerator idGenerator) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    @RequiresConsent(action = "WRITE", patientIdParam = "patientId")
    @Transactional
    public Encounter recordEncounter(
            UUID patientId,
            UUID doctorId,
            UUID appointmentId,
            Region region,
            Instant visitAt,
            String chiefComplaint,
            String doctorNotes,
            EncounterSource source,
            List<List<PrescriptionItem>> prescriptionItemGroups) {
        Instant now = clockProvider.now();
        List<Prescription> prescriptions = prescriptionItemGroups.stream().map(items -> new Prescription(idGenerator.newId(), items)).toList();
        Encounter encounter = Encounter.record(
                idGenerator.newId(), patientId, doctorId, appointmentId, region, visitAt, chiefComplaint, doctorNotes, source, prescriptions,
                now);
        repository.save(encounter);
        eventPublisher.publish(EventEnvelope.<RecordCreatedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("created")
                .aggregateType("encounter")
                .aggregateId(encounter.id().toString())
                .region(region)
                .occurredAt(now)
                .producer("medical-records")
                .payload(new RecordCreatedV1(encounter.id(), patientId, doctorId, appointmentId, visitAt, now))
                .build());
        return encounter;
    }
}
