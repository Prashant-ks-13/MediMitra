package com.medimitra.medicalrecords.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.medicalrecords.application.port.ObservationRepository;
import com.medimitra.medicalrecords.application.port.RecordVersionRepository;
import com.medimitra.medicalrecords.domain.Observation;
import com.medimitra.medicalrecords.domain.ObservationFlag;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Plain unit test of the business logic only — {@code @RequiresConsent} is Spring AOP and never
 * fires on a directly-{@code new}-ed instance; see {@code ObservationServiceConsentEnforcementTest}
 * for proof the annotation is actually wired and enforced.
 */
class ObservationServiceTest {

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    private ObservationService service(ObservationRepository repository, RecordVersionRepository versionRepository, EventPublisher eventPublisher) {
        return new ObservationService(
                repository, versionRepository, eventPublisher, clockProvider, new RandomIdGenerator(),
                new ObjectMapper().registerModule(new JavaTimeModule()));
    }

    @Test
    void recordObservationSavesAndPublishesObservationRecorded() {
        ObservationRepository repository = mock(ObservationRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        ObservationService service = service(repository, mock(RecordVersionRepository.class), eventPublisher);
        UUID patientId = UUID.randomUUID();

        Observation observation = service.recordObservation(
                patientId, Region.IN, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", new BigDecimal("4.0"), new BigDecimal("6.0"),
                Instant.parse("2025-12-31T08:00:00Z"), null);

        assertEquals(patientId, observation.patientId());
        assertEquals(ObservationFlag.NORMAL, observation.flag());
        assertEquals(1, observation.version());
        verify(repository).save(observation);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void correctSnapshotsThePreviousStateBeforeSaving() {
        UUID patientId = UUID.randomUUID();
        UUID observationId = UUID.randomUUID();
        Observation existing = Observation.record(
                observationId, patientId, Region.IN, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", new BigDecimal("4.0"),
                new BigDecimal("6.0"), Instant.parse("2025-12-31T08:00:00Z"), null, clockProvider.now());
        ObservationRepository repository = mock(ObservationRepository.class);
        when(repository.findById(observationId)).thenReturn(Optional.of(existing));
        RecordVersionRepository versionRepository = mock(RecordVersionRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        ObservationService service = service(repository, versionRepository, eventPublisher);

        Observation corrected = service.correct(patientId, observationId, UUID.randomUUID(), new BigDecimal("9.0"), "transcription error");

        assertEquals(2, corrected.version());
        assertEquals(ObservationFlag.HIGH, corrected.flag());
        verify(versionRepository).save(any());
        verify(repository).save(corrected);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void rejectsCorrectWhenTheObservationBelongsToADifferentPatient() {
        UUID observationId = UUID.randomUUID();
        Observation existing = Observation.record(
                observationId, UUID.randomUUID(), Region.IN, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", null, null,
                Instant.now(), null, clockProvider.now());
        ObservationRepository repository = mock(ObservationRepository.class);
        when(repository.findById(observationId)).thenReturn(Optional.of(existing));
        ObservationService service = service(repository, mock(RecordVersionRepository.class), mock(EventPublisher.class));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.correct(UUID.randomUUID(), observationId, UUID.randomUUID(), new BigDecimal("1.0"), "reason"));
    }

    @Test
    void rejectsCorrectOfAnUnknownObservation() {
        ObservationRepository repository = mock(ObservationRepository.class);
        when(repository.findById(any())).thenReturn(Optional.empty());
        ObservationService service = service(repository, mock(RecordVersionRepository.class), mock(EventPublisher.class));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.correct(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("1.0"), "reason"));
    }
}
