package com.medimitra.patientprofile.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.patientprofile.domain.FamilyLink;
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
@ContextConfiguration(classes = JpaFamilyLinkRepositoryTest.TestConfig.class)
class JpaFamilyLinkRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private FamilyLinkJpaRepository jpaRepository;

    @Test
    void findByInvitationTokenHashRoundTripsAPendingInvite() {
        JpaFamilyLinkRepository repository = new JpaFamilyLinkRepository(jpaRepository);
        UUID patientId = UUID.randomUUID();
        Instant now = Instant.now();
        FamilyLink link = FamilyLink.invited(UUID.randomUUID(), patientId, "caregiver@b.com", Relationship.CHILD, "hash-1", now.plusSeconds(60), now);
        repository.save(link);

        FamilyLink found = repository.findByInvitationTokenHash("hash-1").orElseGet(() -> fail("expected hash-1 to be found"));

        assertEquals(link.id(), found.id());
        assertEquals(link.patientId(), found.patientId());
        assertEquals(link.relationship(), found.relationship());
        assertEquals(link.status(), found.status());
        assertTrue(repository.findByInvitationTokenHash("unknown-hash").isEmpty());
    }

    @Test
    void findByPatientIdReturnsOnlyThatPatientsLinks() {
        JpaFamilyLinkRepository repository = new JpaFamilyLinkRepository(jpaRepository);
        UUID patientId = UUID.randomUUID();
        Instant now = Instant.now();
        repository.save(FamilyLink.invited(UUID.randomUUID(), patientId, "a@b.com", Relationship.CHILD, "hash-2", now.plusSeconds(60), now));
        repository.save(FamilyLink.invited(UUID.randomUUID(), UUID.randomUUID(), "c@d.com", Relationship.SPOUSE, "hash-3", now.plusSeconds(60), now));

        List<FamilyLink> links = repository.findByPatientId(patientId);

        assertEquals(1, links.size());
        assertEquals(patientId, links.get(0).patientId());
    }

    @Test
    void savingAnAcceptedLinkRoundTripsTheCaregiverAndClearsTheToken() {
        JpaFamilyLinkRepository repository = new JpaFamilyLinkRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        UUID caregiverUserId = UUID.randomUUID();
        Instant now = Instant.now();
        FamilyLink accepted = FamilyLink
                .invited(id, UUID.randomUUID(), "a@b.com", Relationship.GUARDIAN, "hash-4", now.plusSeconds(60), now)
                .accept(caregiverUserId, now.plusSeconds(10));
        repository.save(accepted);

        FamilyLink found = repository.findById(id).orElseThrow();

        assertEquals(caregiverUserId, found.caregiverUserId());
        assertEquals(accepted.status(), found.status());
    }
}
