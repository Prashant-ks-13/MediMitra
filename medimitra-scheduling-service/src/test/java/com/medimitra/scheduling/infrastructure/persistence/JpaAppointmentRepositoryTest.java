package com.medimitra.scheduling.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.scheduling.domain.Appointment;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as {@code JpaSlotRepositoryTest} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaAppointmentRepositoryTest.TestConfig.class)
class JpaAppointmentRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private AppointmentJpaRepository jpaRepository;

    @Test
    void savePersistsEveryFieldAndFindByIdReturnsIt() {
        JpaAppointmentRepository repository = new JpaAppointmentRepository(jpaRepository);
        Appointment appointment = Appointment.hold(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO",
                Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(appointment);

        Optional<Appointment> found = repository.findById(appointment.id());

        assertTrue(found.isPresent());
        assertEquals(appointment, found.get());
    }

    @Test
    void saveOverwritesAnExistingAppointmentOnCancel() {
        JpaAppointmentRepository repository = new JpaAppointmentRepository(jpaRepository);
        Appointment appointment = Appointment.hold(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO",
                Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(appointment);

        Appointment cancelled = appointment.cancel("patient request", Instant.parse("2026-01-05T09:05:00Z"));
        repository.save(cancelled);

        Appointment found = repository.findById(appointment.id()).orElseThrow();
        assertEquals(cancelled, found);
        assertTrue(found.isCancelled());
    }

    @Test
    void findByIdReturnsEmptyWhenNoSuchAppointmentExists() {
        JpaAppointmentRepository repository = new JpaAppointmentRepository(jpaRepository);

        assertFalse(repository.findById(UUID.randomUUID()).isPresent());
    }
}
