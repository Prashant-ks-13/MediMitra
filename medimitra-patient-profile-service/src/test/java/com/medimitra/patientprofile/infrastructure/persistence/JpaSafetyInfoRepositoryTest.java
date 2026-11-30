package com.medimitra.patientprofile.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.patientprofile.domain.Allergy;
import com.medimitra.patientprofile.domain.AllergySeverity;
import com.medimitra.patientprofile.domain.EmergencyContact;
import com.medimitra.patientprofile.domain.SafetyInfo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as {@code JpaPatientRepositoryTest} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaSafetyInfoRepositoryTest.TestConfig.class)
class JpaSafetyInfoRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private SafetyInfoJpaRepository jpaRepository;

    @Test
    void isEmptyWhenNothingWasEverSaved() {
        JpaSafetyInfoRepository repository = new JpaSafetyInfoRepository(jpaRepository);

        assertTrue(repository.findByPatientId(UUID.randomUUID()).isEmpty());
    }

    @Test
    void roundTripsAllergiesAndEmergencyContacts() {
        JpaSafetyInfoRepository repository = new JpaSafetyInfoRepository(jpaRepository);
        UUID patientId = UUID.randomUUID();
        Instant now = Instant.now();
        List<Allergy> allergies = List.of(
                new Allergy("Penicillin", AllergySeverity.SEVERE, "Anaphylaxis"), new Allergy("Dust", AllergySeverity.MILD, null));
        List<EmergencyContact> contacts = List.of(new EmergencyContact("Asha Rao", Relationship.SPOUSE, "+91-9000000000"));
        SafetyInfo info = SafetyInfo.empty(patientId).withDetails(allergies, contacts, now);
        repository.save(info);

        SafetyInfo found = repository.findByPatientId(patientId).orElseGet(() -> fail("expected safety info to be found"));

        assertEquals(2, found.allergies().size());
        assertEquals(1, found.emergencyContacts().size());
        assertEquals(now, found.updatedAt());
    }

    @Test
    void savingAgainReplacesThePreviousLists() {
        JpaSafetyInfoRepository repository = new JpaSafetyInfoRepository(jpaRepository);
        UUID patientId = UUID.randomUUID();
        Instant now = Instant.now();
        repository.save(SafetyInfo
                .empty(patientId)
                .withDetails(List.of(new Allergy("Peanuts", AllergySeverity.MODERATE, null)), List.of(), now));

        repository.save(SafetyInfo.empty(patientId).withDetails(List.of(), List.of(), now.plusSeconds(1)));

        SafetyInfo found = repository.findByPatientId(patientId).orElseThrow();
        assertTrue(found.allergies().isEmpty());
    }
}
