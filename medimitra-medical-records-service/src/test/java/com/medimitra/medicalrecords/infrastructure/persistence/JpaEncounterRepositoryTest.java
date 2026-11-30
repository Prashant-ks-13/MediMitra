package com.medimitra.medicalrecords.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Region;
import com.medimitra.medicalrecords.domain.Encounter;
import com.medimitra.medicalrecords.domain.EncounterSource;
import com.medimitra.medicalrecords.domain.Prescription;
import com.medimitra.medicalrecords.domain.PrescriptionItem;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as {@code JpaPatientRepositoryTest} in patient-profile-service — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaEncounterRepositoryTest.TestConfig.class)
class JpaEncounterRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private EncounterJpaRepository jpaRepository;

    @Test
    void findByIdRoundTripsAnEncounterWithNoPrescriptions() {
        JpaEncounterRepository repository = new JpaEncounterRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        Encounter encounter = Encounter.record(
                id, UUID.randomUUID(), UUID.randomUUID(), null, Region.IN, now.minusSeconds(60), "fatigue", "stable", EncounterSource.VISIT,
                List.of(), now);
        repository.save(encounter);

        Encounter found = repository.findById(id).orElseThrow();

        assertEquals(encounter.patientId(), found.patientId());
        assertEquals(encounter.doctorId(), found.doctorId());
        assertEquals(encounter.source(), found.source());
        assertTrue(found.prescriptions().isEmpty());
    }

    @Test
    void findByIdRoundTripsMultiplePrescriptionsAsSeparateGroups() {
        JpaEncounterRepository repository = new JpaEncounterRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        Prescription first = new Prescription(UUID.randomUUID(), List.of(new PrescriptionItem("A", "1", "once", 1)));
        Prescription second = new Prescription(
                UUID.randomUUID(), List.of(new PrescriptionItem("B", "2", "twice", 2), new PrescriptionItem("C", "3", "thrice", 3)));
        Encounter encounter = Encounter.record(
                id, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), Region.EU, now, null, "notes", EncounterSource.TELEHEALTH,
                List.of(first, second), now);
        repository.save(encounter);

        Encounter found = repository.findById(id).orElseThrow();

        assertEquals(2, found.prescriptions().size());
        assertEquals(1, found.prescriptions().get(0).items().size());
        assertEquals(2, found.prescriptions().get(1).items().size());
    }

    @Test
    void findByPatientIdReturnsOnlyThatPatientsEncounters() {
        JpaEncounterRepository repository = new JpaEncounterRepository(jpaRepository);
        UUID patientId = UUID.randomUUID();
        Instant now = Instant.now();
        repository.save(Encounter.record(
                UUID.randomUUID(), patientId, UUID.randomUUID(), null, Region.IN, now, null, null, EncounterSource.MANUAL, List.of(), now));
        repository.save(Encounter.record(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, Region.IN, now, null, null, EncounterSource.MANUAL, List.of(),
                now));

        List<Encounter> encounters = repository.findByPatientId(patientId);

        assertEquals(1, encounters.size());
        assertEquals(patientId, encounters.get(0).patientId());
    }
}
