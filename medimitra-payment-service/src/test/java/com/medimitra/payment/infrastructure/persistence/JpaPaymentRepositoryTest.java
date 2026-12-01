package com.medimitra.payment.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.ProviderType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as Scheduling's {@code JpaSlotRepositoryTest} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaPaymentRepositoryTest.TestConfig.class)
class JpaPaymentRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private PaymentJpaRepository jpaRepository;

    @Test
    void savePersistsEveryFieldAndFindByIdReturnsIt() {
        JpaPaymentRepository repository = new JpaPaymentRepository(jpaRepository);
        Payment payment = Payment.create(
                UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                ProviderType.RAZORPAY, Region.IN, Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(payment);

        Optional<Payment> found = repository.findById(payment.id());

        assertTrue(found.isPresent());
        assertEquals(payment, found.get());
    }

    @Test
    void saveOverwritesAnExistingPaymentOnMarkPending() {
        JpaPaymentRepository repository = new JpaPaymentRepository(jpaRepository);
        Payment created = Payment.create(
                UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                ProviderType.RAZORPAY, Region.IN, Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(created);

        Payment pending = created.markPending("order_abc", Instant.parse("2026-01-05T09:00:01Z"));
        repository.save(pending);

        Payment found = repository.findById(created.id()).orElseThrow();
        assertEquals(pending, found);
    }

    @Test
    void existsActiveForBookingIsTrueWhileThePaymentIsLive() {
        JpaPaymentRepository repository = new JpaPaymentRepository(jpaRepository);
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());
        Payment payment = Payment.create(
                UUID.randomUUID(), booking, new Money(50000, "INR"), ProviderType.RAZORPAY, Region.IN,
                Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(payment);

        assertTrue(repository.existsActiveForBooking(booking.type(), booking.id()));
    }

    @Test
    void existsActiveForBookingIsFalseWhenNoPaymentExistsForThatBooking() {
        JpaPaymentRepository repository = new JpaPaymentRepository(jpaRepository);

        assertFalse(repository.existsActiveForBooking(BookingType.APPOINTMENT, UUID.randomUUID()));
    }

    @Test
    void findByIdReturnsEmptyWhenNoSuchPaymentExists() {
        JpaPaymentRepository repository = new JpaPaymentRepository(jpaRepository);

        assertFalse(repository.findById(UUID.randomUUID()).isPresent());
    }

    @Test
    void findByProviderAndProviderPaymentIdReturnsTheMatchingPayment() {
        JpaPaymentRepository repository = new JpaPaymentRepository(jpaRepository);
        Payment pending = Payment
                .create(
                        UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                        ProviderType.RAZORPAY, Region.IN, Instant.parse("2026-01-05T09:00:00Z"))
                .markPending("order_abc", Instant.parse("2026-01-05T09:00:01Z"));
        repository.save(pending);

        Optional<Payment> found = repository.findByProviderAndProviderPaymentId(ProviderType.RAZORPAY, "order_abc");

        assertTrue(found.isPresent());
        assertEquals(pending, found.get());
    }

    @Test
    void saveOverwritesAnExistingPaymentOnFailAndKeepsTheFailureReason() {
        JpaPaymentRepository repository = new JpaPaymentRepository(jpaRepository);
        Payment pending = Payment
                .create(
                        UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                        ProviderType.RAZORPAY, Region.IN, Instant.parse("2026-01-05T09:00:00Z"))
                .markPending("order_abc", Instant.parse("2026-01-05T09:00:01Z"));
        repository.save(pending);

        Payment failed = pending.fail("card_declined", Instant.parse("2026-01-05T09:00:02Z"));
        repository.save(failed);

        Payment found = repository.findById(pending.id()).orElseThrow();
        assertEquals(failed, found);
        assertEquals("card_declined", found.failureReason());
    }

    @Test
    void findStalePendingReturnsOnlyPendingOrAuthorizedUpdatedBeforeTheThreshold() {
        JpaPaymentRepository repository = new JpaPaymentRepository(jpaRepository);
        Instant staleUpdatedAt = Instant.parse("2026-01-05T09:00:00Z");
        Instant freshUpdatedAt = Instant.parse("2026-01-05T09:20:00Z");
        Payment stalePending = Payment
                .create(UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"), ProviderType.RAZORPAY, Region.IN, staleUpdatedAt)
                .markPending("order_stale", staleUpdatedAt);
        Payment freshPending = Payment
                .create(UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"), ProviderType.RAZORPAY, Region.IN, freshUpdatedAt)
                .markPending("order_fresh", freshUpdatedAt);
        Payment staleCaptured = Payment
                .create(UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"), ProviderType.RAZORPAY, Region.IN, staleUpdatedAt)
                .markPending("order_captured", staleUpdatedAt)
                .capture(50000, staleUpdatedAt);
        repository.save(stalePending);
        repository.save(freshPending);
        repository.save(staleCaptured);

        java.util.List<Payment> found = repository.findStalePending(Instant.parse("2026-01-05T09:10:00Z"));

        assertEquals(1, found.size());
        assertEquals(stalePending.id(), found.get(0).id());
    }
}
