package com.medimitra.bookingsaga.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.bookingsaga.domain.BookingSaga;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.List;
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
@ContextConfiguration(classes = JpaSagaRepositoryTest.TestConfig.class)
class JpaSagaRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private BookingSagaJpaRepository jpaRepository;

    @Test
    void savePersistsEveryFieldAndFindByAppointmentIdReturnsIt() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);
        UUID appointmentId = UUID.randomUUID();
        BookingSaga saga = BookingSaga.create(
                UUID.randomUUID(), appointmentId, UUID.randomUUID(), new Money(50_000, "INR"), Region.IN, Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(saga);

        Optional<BookingSaga> found = repository.findByAppointmentId(appointmentId);

        assertTrue(found.isPresent());
        assertEquals(saga, found.get());
    }

    @Test
    void saveOverwritesAnExistingSagaOnConfirm() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);
        UUID appointmentId = UUID.randomUUID();
        BookingSaga saga = BookingSaga.create(
                UUID.randomUUID(), appointmentId, UUID.randomUUID(), new Money(50_000, "INR"), Region.IN, Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(saga);

        BookingSaga confirmed = saga.confirm(Instant.parse("2026-01-05T09:05:00Z"));
        repository.save(confirmed);

        BookingSaga found = repository.findByAppointmentId(appointmentId).orElseThrow();
        assertEquals(confirmed, found);
        assertEquals(com.medimitra.bookingsaga.domain.SagaStatus.CONFIRMED, found.status());
    }

    @Test
    void findByAppointmentIdReturnsEmptyWhenNoSagaExists() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);

        assertFalse(repository.findByAppointmentId(UUID.randomUUID()).isPresent());
    }

    @Test
    void findStuckPaymentCreatedReturnsOnlyOldPaymentCreatedSagas() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);
        BookingSaga old = BookingSaga.create(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new Money(50_000, "INR"), Region.IN,
                Instant.parse("2026-01-05T09:00:00Z"));
        BookingSaga recent = BookingSaga.create(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new Money(50_000, "INR"), Region.IN,
                Instant.parse("2026-01-05T09:09:00Z"));
        BookingSaga confirmedOld = BookingSaga.create(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new Money(50_000, "INR"), Region.IN,
                        Instant.parse("2026-01-05T09:00:00Z"))
                .confirm(Instant.parse("2026-01-05T09:01:00Z"));
        repository.save(old);
        repository.save(recent);
        repository.save(confirmedOld);

        List<BookingSaga> stuck = repository.findStuckPaymentCreated(Instant.parse("2026-01-05T09:05:00Z"));

        assertEquals(1, stuck.size());
        assertEquals(old.appointmentId(), stuck.get(0).appointmentId());
    }
}
