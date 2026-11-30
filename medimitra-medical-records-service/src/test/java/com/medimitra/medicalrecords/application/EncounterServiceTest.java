package com.medimitra.medicalrecords.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.medicalrecords.application.port.EncounterRepository;
import com.medimitra.medicalrecords.domain.Encounter;
import com.medimitra.medicalrecords.domain.EncounterSource;
import com.medimitra.medicalrecords.domain.PrescriptionItem;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Plain unit test of the business logic only — {@code @RequiresConsent} is Spring AOP and never
 * fires on a directly-{@code new}-ed instance; see {@code EncounterServiceConsentEnforcementTest}
 * for proof the annotation is actually wired and enforced.
 */
class EncounterServiceTest {

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    @Test
    void recordEncounterSavesAndPublishesRecordCreated() {
        EncounterRepository repository = mock(EncounterRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        EncounterService service = new EncounterService(repository, eventPublisher, clockProvider, new RandomIdGenerator());
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        Instant visitAt = Instant.parse("2025-12-31T10:00:00Z");

        Encounter encounter = service.recordEncounter(
                patientId, doctorId, null, Region.IN, visitAt, "fever", "prescribed paracetamol", EncounterSource.VISIT,
                List.of(List.of(new PrescriptionItem("Paracetamol", "500mg", "thrice daily", 5))));

        assertEquals(patientId, encounter.patientId());
        assertEquals(doctorId, encounter.doctorId());
        assertEquals(1, encounter.prescriptions().size());
        assertEquals(1, encounter.prescriptions().get(0).items().size());
        assertEquals(clockProvider.now(), encounter.createdAt());
        verify(repository).save(encounter);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void recordEncounterGeneratesADistinctPrescriptionIdPerGroup() {
        EncounterRepository repository = mock(EncounterRepository.class);
        EncounterService service = new EncounterService(repository, mock(EventPublisher.class), clockProvider, new RandomIdGenerator());

        Encounter encounter = service.recordEncounter(
                UUID.randomUUID(), UUID.randomUUID(), null, Region.IN, Instant.now(), null, null, EncounterSource.MANUAL,
                List.of(List.of(new PrescriptionItem("A", "1", "once", 1)), List.of(new PrescriptionItem("B", "2", "twice", 2))));

        assertEquals(2, encounter.prescriptions().size());
        org.junit.jupiter.api.Assertions.assertNotEquals(
                encounter.prescriptions().get(0).id(), encounter.prescriptions().get(1).id());
    }
}
