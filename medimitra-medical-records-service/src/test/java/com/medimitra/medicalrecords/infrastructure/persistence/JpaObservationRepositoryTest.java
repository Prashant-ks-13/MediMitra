package com.medimitra.medicalrecords.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.medimitra.common.core.Region;
import com.medimitra.medicalrecords.domain.Observation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as {@code JpaEncounterRepositoryTest} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaObservationRepositoryTest.TestConfig.class)
class JpaObservationRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private ObservationJpaRepository jpaRepository;

    @Test
    void findByIdRoundTripsTheDomainRecordIncludingFlagAndVersion() {
        JpaObservationRepository repository = new JpaObservationRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        Instant observedAt = Instant.now();
        Observation observation = Observation.record(
                id, UUID.randomUUID(), Region.EU, "HBA1C", "Hemoglobin A1c", new BigDecimal("9.0"), "%", new BigDecimal("4.0"),
                new BigDecimal("6.0"), observedAt, UUID.randomUUID(), observedAt);
        repository.save(observation);

        Observation found = repository.findById(id).orElseThrow();

        assertEquals(observation.patientId(), found.patientId());
        assertEquals(observation.flag(), found.flag());
        assertEquals(observation.version(), found.version());
        assertEquals(observation.value(), found.value());
        assertEquals(observation.sourceDocumentId(), found.sourceDocumentId());
    }

    @Test
    void savingACorrectionRoundTripsTheBumpedVersion() {
        JpaObservationRepository repository = new JpaObservationRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        Observation original = Observation.record(
                id, UUID.randomUUID(), Region.US, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", null, null, now, null, now);
        repository.save(original);

        Observation corrected = original.correct(new BigDecimal("6.1"), now.plusSeconds(10));
        repository.save(corrected);

        Observation found = repository.findById(id).orElseThrow();
        assertEquals(2, found.version());
        assertEquals(new BigDecimal("6.1"), found.value());
    }

    @Test
    void findByPatientIdReturnsOnlyThatPatientsObservations() {
        JpaObservationRepository repository = new JpaObservationRepository(jpaRepository);
        UUID patientId = UUID.randomUUID();
        Instant now = Instant.now();
        repository.save(Observation.record(
                UUID.randomUUID(), patientId, Region.IN, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", null, null, now, null, now));
        repository.save(Observation.record(
                UUID.randomUUID(), UUID.randomUUID(), Region.IN, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", null, null, now, null,
                now));

        List<Observation> observations = repository.findByPatientId(patientId);

        assertEquals(1, observations.size());
        assertEquals(patientId, observations.get(0).patientId());
    }
}
