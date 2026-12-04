package com.medimitra.providerdirectory.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.providerdirectory.domain.Lab;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as {@code JpaAppointmentRepositoryTest} in {@code medimitra-scheduling-service} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaLabRepositoryTest.TestConfig.class)
class JpaLabRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private LabJpaRepository jpaRepository;

    @Test
    void savePersistsEveryFieldAndFindByIdReturnsIt() {
        JpaLabRepository repository = new JpaLabRepository(jpaRepository);
        Lab lab = Lab.create(
                UUID.randomUUID(), "Metropolis Labs", "Mumbai", "1 Lab Street", "NABL", true, "base64-encoded-public-key",
                Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(lab);

        Optional<Lab> found = repository.findById(lab.id());

        assertTrue(found.isPresent());
        assertEquals(lab, found.get());
    }

    @Test
    void findByIdReturnsEmptyWhenNoSuchLabExists() {
        JpaLabRepository repository = new JpaLabRepository(jpaRepository);

        assertFalse(repository.findById(UUID.randomUUID()).isPresent());
    }
}
