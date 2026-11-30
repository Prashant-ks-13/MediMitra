package com.medimitra.medicalrecords.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimitra.common.contracts.event.ObservationRecordedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.RequiresConsent;
import com.medimitra.medicalrecords.MedicalRecordsErrorCodes;
import com.medimitra.medicalrecords.application.port.ObservationRepository;
import com.medimitra.medicalrecords.application.port.RecordVersionRepository;
import com.medimitra.medicalrecords.domain.Observation;
import com.medimitra.medicalrecords.domain.RecordVersion;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code POST /records/{patientId}/observations} and
 * {@code POST /records/{patientId}/observations/{id}/correct}. Authorization is delegated to
 * {@code @RequiresConsent}, same as {@link EncounterService}. {@code patientId} is part of both
 * method signatures (not just {@code observationId}) specifically so the annotation can check it
 * declaratively before the method body runs; {@link #findOwned} then re-verifies the fetched
 * observation actually belongs to that same patientId — otherwise a caller with consent for their
 * OWN patient could pass that patientId while correcting an observation that actually belongs to
 * someone else entirely.
 */
public class ObservationService {

    private final ObservationRepository repository;
    private final RecordVersionRepository versionRepository;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;

    public ObservationService(
            ObservationRepository repository,
            RecordVersionRepository versionRepository,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            ObjectMapper objectMapper) {
        this.repository = repository;
        this.versionRepository = versionRepository;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
        this.objectMapper = objectMapper;
    }

    @RequiresConsent(action = "WRITE", patientIdParam = "patientId")
    @Transactional
    public Observation recordObservation(
            UUID patientId,
            Region region,
            String testCode,
            String testName,
            BigDecimal value,
            String unit,
            BigDecimal refLow,
            BigDecimal refHigh,
            Instant observedAt,
            UUID sourceDocumentId) {
        Instant now = clockProvider.now();
        Observation observation = Observation.record(
                idGenerator.newId(), patientId, region, testCode, testName, value, unit, refLow, refHigh, observedAt, sourceDocumentId, now);
        repository.save(observation);
        publishRecorded(observation, now);
        return observation;
    }

    @RequiresConsent(action = "WRITE", patientIdParam = "patientId")
    @Transactional
    public Observation correct(UUID patientId, UUID observationId, UUID changedBy, BigDecimal newValue, String reason) {
        Observation existing = findOwned(patientId, observationId);
        Instant now = clockProvider.now();
        versionRepository.save(
                RecordVersion.snapshot(idGenerator.newId(), "observation", observationId, writeSnapshot(existing), changedBy, reason, now));
        Observation corrected = existing.correct(newValue, now);
        repository.save(corrected);
        publishRecorded(corrected, now);
        return corrected;
    }

    private Observation findOwned(UUID patientId, UUID observationId) {
        Observation observation = repository
                .findById(observationId)
                .orElseThrow(() -> new ResourceNotFoundException(MedicalRecordsErrorCodes.OBSERVATION_NOT_FOUND, "no observation " + observationId));
        if (!observation.patientId().equals(patientId)) {
            throw new ResourceNotFoundException(MedicalRecordsErrorCodes.OBSERVATION_NOT_FOUND, "no observation " + observationId);
        }
        return observation;
    }

    private void publishRecorded(Observation observation, Instant now) {
        eventPublisher.publish(EventEnvelope.<ObservationRecordedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("recorded")
                .aggregateType("observation")
                .aggregateId(observation.id().toString())
                .region(observation.region())
                .occurredAt(now)
                .producer("medical-records")
                .payload(new ObservationRecordedV1(
                        observation.id(), observation.patientId(), observation.testCode(), observation.flag().name(),
                        observation.sourceDocumentId(), observation.observedAt()))
                .build());
    }

    private String writeSnapshot(Observation observation) {
        try {
            return objectMapper.writeValueAsString(observation);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to snapshot observation " + observation.id(), e);
        }
    }
}
