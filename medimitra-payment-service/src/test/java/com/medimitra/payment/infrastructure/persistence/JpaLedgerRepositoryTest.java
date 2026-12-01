package com.medimitra.payment.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.payment.domain.LedgerEntry;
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
@ContextConfiguration(classes = JpaLedgerRepositoryTest.TestConfig.class)
class JpaLedgerRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private LedgerJpaRepository jpaRepository;

    @Test
    void findLastHashReturnsEmptyWhenNothingHasBeenRecorded() {
        JpaLedgerRepository repository = new JpaLedgerRepository(jpaRepository);

        assertFalse(repository.findLastHash().isPresent());
    }

    @Test
    void findLastHashReturnsTheMostRecentlySavedEntrysHash() {
        JpaLedgerRepository repository = new JpaLedgerRepository(jpaRepository);
        UUID referenceId = UUID.randomUUID();
        LedgerEntry first = LedgerEntry.create(
                UUID.randomUUID(), "PROVIDER_CLEARING:RAZORPAY", 50000, 0, "INR", referenceId, "PAYMENT_CAPTURE", "GENESIS",
                Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(first);
        LedgerEntry second = LedgerEntry.create(
                UUID.randomUUID(), "PATIENT_RECEIVABLES", 0, 50000, "INR", referenceId, "PAYMENT_CAPTURE", first.hash(),
                Instant.parse("2026-01-05T09:00:01Z"));
        repository.save(second);

        Optional<String> lastHash = repository.findLastHash();

        assertTrue(lastHash.isPresent());
        assertEquals(second.hash(), lastHash.get());
    }
}
