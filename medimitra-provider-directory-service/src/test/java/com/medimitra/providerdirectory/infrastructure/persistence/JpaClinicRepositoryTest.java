package com.medimitra.providerdirectory.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.providerdirectory.domain.Clinic;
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
@ContextConfiguration(classes = JpaClinicRepositoryTest.TestConfig.class)
class JpaClinicRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private ClinicJpaRepository jpaRepository;

    @Test
    void savePersistsEveryFieldAndFindByIdReturnsIt() {
        JpaClinicRepository repository = new JpaClinicRepository(jpaRepository);
        Clinic clinic = Clinic.create(UUID.randomUUID(), "Apollo", "Chennai", "123 Main St", Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(clinic);

        Optional<Clinic> found = repository.findById(clinic.id());

        assertTrue(found.isPresent());
        assertEquals(clinic, found.get());
    }

    @Test
    void findByIdReturnsEmptyWhenNoSuchClinicExists() {
        JpaClinicRepository repository = new JpaClinicRepository(jpaRepository);

        assertFalse(repository.findById(UUID.randomUUID()).isPresent());
    }
}
