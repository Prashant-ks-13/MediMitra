package com.medimitra.medicalrecords.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Region;
import com.medimitra.medicalrecords.application.port.EncounterRepository;
import com.medimitra.medicalrecords.application.port.ObservationRepository;
import com.medimitra.medicalrecords.domain.Encounter;
import com.medimitra.medicalrecords.domain.EncounterSource;
import com.medimitra.medicalrecords.domain.Observation;
import com.medimitra.medicalrecords.domain.TimelineEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Plain unit test of the business logic only — {@code @RequiresConsent} is Spring AOP and never
 * fires on a directly-{@code new}-ed instance; see {@code TimelineQueryServiceConsentEnforcementTest}
 * for proof the annotation is actually wired and enforced for reads too.
 */
class TimelineQueryServiceTest {

    @Test
    void timelineMergesAndSortsEncountersAndObservationsChronologically() {
        UUID patientId = UUID.randomUUID();
        Encounter encounter = Encounter.record(
                UUID.randomUUID(), patientId, UUID.randomUUID(), null, Region.IN, Instant.parse("2026-01-02T00:00:00Z"), null, null,
                EncounterSource.VISIT, List.of(), Instant.now());
        Observation earlierObservation = Observation.record(
                UUID.randomUUID(), patientId, Region.IN, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", null, null,
                Instant.parse("2026-01-01T00:00:00Z"), null, Instant.now());
        EncounterRepository encounterRepository = mock(EncounterRepository.class);
        when(encounterRepository.findByPatientId(patientId)).thenReturn(List.of(encounter));
        ObservationRepository observationRepository = mock(ObservationRepository.class);
        when(observationRepository.findByPatientId(patientId)).thenReturn(List.of(earlierObservation));
        TimelineQueryService service = new TimelineQueryService(encounterRepository, observationRepository);

        List<TimelineEntry> timeline = service.timeline(patientId, null, null);

        assertEquals(2, timeline.size());
        assertEquals(earlierObservation.observedAt(), timeline.get(0).occurredAt());
        assertEquals(encounter.visitAt(), timeline.get(1).occurredAt());
    }

    @Test
    void timelineExcludesEntriesOutsideTheRequestedRange() {
        UUID patientId = UUID.randomUUID();
        Observation tooEarly = Observation.record(
                UUID.randomUUID(), patientId, Region.IN, "HBA1C", "A1c", new BigDecimal("5.5"), "%", null, null,
                Instant.parse("2025-01-01T00:00:00Z"), null, Instant.now());
        Observation inRange = Observation.record(
                UUID.randomUUID(), patientId, Region.IN, "HBA1C", "A1c", new BigDecimal("5.5"), "%", null, null,
                Instant.parse("2026-06-01T00:00:00Z"), null, Instant.now());
        EncounterRepository encounterRepository = mock(EncounterRepository.class);
        when(encounterRepository.findByPatientId(patientId)).thenReturn(List.of());
        ObservationRepository observationRepository = mock(ObservationRepository.class);
        when(observationRepository.findByPatientId(patientId)).thenReturn(List.of(tooEarly, inRange));
        TimelineQueryService service = new TimelineQueryService(encounterRepository, observationRepository);

        List<TimelineEntry> timeline = service.timeline(
                patientId, Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2026-12-31T00:00:00Z"));

        assertEquals(1, timeline.size());
        assertEquals(inRange.observedAt(), timeline.get(0).occurredAt());
    }

    @Test
    void observationsWithNoTestCodeReturnsEverythingForThePatient() {
        UUID patientId = UUID.randomUUID();
        Observation observation = Observation.record(
                UUID.randomUUID(), patientId, Region.IN, "HBA1C", "A1c", new BigDecimal("5.5"), "%", null, null, Instant.now(), null,
                Instant.now());
        ObservationRepository observationRepository = mock(ObservationRepository.class);
        when(observationRepository.findByPatientId(patientId)).thenReturn(List.of(observation));
        TimelineQueryService service = new TimelineQueryService(mock(EncounterRepository.class), observationRepository);

        assertEquals(List.of(observation), service.observations(patientId, null));
    }

    @Test
    void observationsWithATestCodeFiltersAtTheRepository() {
        UUID patientId = UUID.randomUUID();
        Observation observation = Observation.record(
                UUID.randomUUID(), patientId, Region.IN, "HBA1C", "A1c", new BigDecimal("5.5"), "%", null, null, Instant.now(), null,
                Instant.now());
        ObservationRepository observationRepository = mock(ObservationRepository.class);
        when(observationRepository.findByPatientIdAndTestCode(patientId, "HBA1C")).thenReturn(List.of(observation));
        TimelineQueryService service = new TimelineQueryService(mock(EncounterRepository.class), observationRepository);

        assertEquals(List.of(observation), service.observations(patientId, "HBA1C"));
    }
}
