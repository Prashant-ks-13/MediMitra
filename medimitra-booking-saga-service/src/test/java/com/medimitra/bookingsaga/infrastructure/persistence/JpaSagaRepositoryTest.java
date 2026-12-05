package com.medimitra.bookingsaga.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.bookingsaga.domain.BookingSaga;
import com.medimitra.bookingsaga.domain.BookingType;
import com.medimitra.bookingsaga.domain.SagaStatus;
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
    void savePersistsEveryFieldAndFindByBookingReferenceIdReturnsIt() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);
        UUID appointmentId = UUID.randomUUID();
        BookingSaga saga = BookingSaga.create(
                UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, UUID.randomUUID(), new Money(50_000, "INR"), Region.IN,
                Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(saga);

        Optional<BookingSaga> found = repository.findByBookingReferenceId(appointmentId);

        assertTrue(found.isPresent());
        assertEquals(saga, found.get());
    }

    @Test
    void savePersistsTheBookingTypeForALabOrder() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);
        UUID labOrderId = UUID.randomUUID();
        BookingSaga saga = BookingSaga.create(
                UUID.randomUUID(), BookingType.LAB_ORDER, labOrderId, UUID.randomUUID(), new Money(8_000, "INR"), Region.IN,
                Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(saga);

        BookingSaga found = repository.findByBookingReferenceId(labOrderId).orElseThrow();

        assertEquals(BookingType.LAB_ORDER, found.bookingType());
    }

    @Test
    void saveOverwritesAnExistingSagaOnConfirm() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);
        UUID appointmentId = UUID.randomUUID();
        BookingSaga saga = BookingSaga.create(
                UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, UUID.randomUUID(), new Money(50_000, "INR"), Region.IN,
                Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(saga);

        BookingSaga confirmed = saga.confirm(Instant.parse("2026-01-05T09:05:00Z"));
        repository.save(confirmed);

        BookingSaga found = repository.findByBookingReferenceId(appointmentId).orElseThrow();
        assertEquals(confirmed, found);
        assertEquals(SagaStatus.CONFIRMED, found.status());
    }

    @Test
    void findByBookingReferenceIdReturnsEmptyWhenNoSagaExists() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);

        assertFalse(repository.findByBookingReferenceId(UUID.randomUUID()).isPresent());
    }

    @Test
    void findStuckPaymentCreatedReturnsOnlyOldPaymentCreatedSagas() {
        JpaSagaRepository repository = new JpaSagaRepository(jpaRepository);
        BookingSaga old = BookingSaga.create(
                UUID.randomUUID(), BookingType.APPOINTMENT, UUID.randomUUID(), UUID.randomUUID(), new Money(50_000, "INR"), Region.IN,
                Instant.parse("2026-01-05T09:00:00Z"));
        BookingSaga recent = BookingSaga.create(
                UUID.randomUUID(), BookingType.APPOINTMENT, UUID.randomUUID(), UUID.randomUUID(), new Money(50_000, "INR"), Region.IN,
                Instant.parse("2026-01-05T09:09:00Z"));
        BookingSaga confirmedOld = BookingSaga
                .create(
                        UUID.randomUUID(), BookingType.APPOINTMENT, UUID.randomUUID(), UUID.randomUUID(), new Money(50_000, "INR"), Region.IN,
                        Instant.parse("2026-01-05T09:00:00Z"))
                .confirm(Instant.parse("2026-01-05T09:01:00Z"));
        repository.save(old);
        repository.save(recent);
        repository.save(confirmedOld);

        List<BookingSaga> stuck = repository.findStuckPaymentCreated(Instant.parse("2026-01-05T09:05:00Z"));

        assertEquals(1, stuck.size());
        assertEquals(old.bookingReferenceId(), stuck.get(0).bookingReferenceId());
    }
}
