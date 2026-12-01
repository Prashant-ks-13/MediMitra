package com.medimitra.scheduling.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.scheduling.domain.Slot;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Same isolation technique as patient-profile-service's {@code JpaPatientRepositoryTest} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaSlotRepositoryTest.TestConfig.class)
class JpaSlotRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private SlotJpaRepository jpaRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void findByDoctorIdAndTimeRangeReturnsOnlySlotsFullyWithinTheRange() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID doctorId = UUID.randomUUID();
        Instant day = Instant.parse("2026-01-05T09:00:00Z");
        Slot inRange = Slot.open(UUID.randomUUID(), doctorId, day, day.plusSeconds(1800));
        Slot outOfRange = Slot.open(UUID.randomUUID(), doctorId, day.plusSeconds(90000), day.plusSeconds(91800));
        Slot otherDoctor = Slot.open(UUID.randomUUID(), UUID.randomUUID(), day, day.plusSeconds(1800));
        repository.saveAll(List.of(inRange, outOfRange, otherDoctor));

        List<Slot> found = repository.findByDoctorIdAndTimeRange(doctorId, day, day.plusSeconds(3600));

        assertEquals(1, found.size());
        assertEquals(inRange.id(), found.get(0).id());
    }

    @Test
    void saveAllPersistsEveryField() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        Slot slot = Slot.open(id, doctorId, start, start.plusSeconds(1800));
        repository.saveAll(List.of(slot));

        List<Slot> found = repository.findByDoctorIdAndTimeRange(doctorId, start, start.plusSeconds(1800));

        assertEquals(1, found.size());
        assertEquals(slot, found.get(0));
        assertTrue(found.get(0).holdId() == null);
    }

    @Test
    void findExpiredHoldsReturnsOnlyHeldSlotsPastTheirHeldUntil() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        UUID expiredId = UUID.randomUUID();
        UUID stillHeldId = UUID.randomUUID();
        UUID openId = UUID.randomUUID();
        repository.saveAll(List.of(
                Slot.open(expiredId, UUID.randomUUID(), start, start.plusSeconds(1800)),
                Slot.open(stillHeldId, UUID.randomUUID(), start, start.plusSeconds(1800)),
                Slot.open(openId, UUID.randomUUID(), start, start.plusSeconds(1800))));
        repository.tryHold(expiredId, UUID.randomUUID(), start.plusSeconds(600), start);
        repository.tryHold(stillHeldId, UUID.randomUUID(), start.plusSeconds(2000), start);

        List<Slot> expired = repository.findExpiredHolds(start.plusSeconds(700));

        assertEquals(1, expired.size());
        assertEquals(expiredId, expired.get(0).id());
    }

    @Test
    void tryHoldClaimsAnOpenSlot() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID slotId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        repository.saveAll(List.of(Slot.open(slotId, UUID.randomUUID(), start, start.plusSeconds(1800))));

        boolean claimed = repository.tryHold(slotId, UUID.randomUUID(), start.plusSeconds(600), start);

        assertTrue(claimed);
    }

    @Test
    void tryHoldFailsWhenTheSlotIsAlreadyHeldAndNotExpired() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID slotId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        repository.saveAll(List.of(Slot.open(slotId, UUID.randomUUID(), start, start.plusSeconds(1800))));
        repository.tryHold(slotId, UUID.randomUUID(), start.plusSeconds(600), start);

        boolean claimedAgain = repository.tryHold(slotId, UUID.randomUUID(), start.plusSeconds(600), start.plusSeconds(10));

        assertFalse(claimedAgain);
    }

    @Test
    void tryHoldSucceedsWhenTheExistingHoldHasExpired() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID slotId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        repository.saveAll(List.of(Slot.open(slotId, UUID.randomUUID(), start, start.plusSeconds(1800))));
        repository.tryHold(slotId, UUID.randomUUID(), start.plusSeconds(600), start);

        boolean reclaimed = repository.tryHold(slotId, UUID.randomUUID(), start.plusSeconds(1200), start.plusSeconds(700));

        assertTrue(reclaimed);
    }

    @Test
    void releaseReturnsTheSlotToOpenWhenTheHoldIdMatches() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID slotId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        repository.saveAll(List.of(Slot.open(slotId, doctorId, start, start.plusSeconds(1800))));
        UUID holdId = UUID.randomUUID();
        repository.tryHold(slotId, holdId, start.plusSeconds(600), start);

        repository.release(slotId, holdId);

        Slot found = repository.findByDoctorIdAndTimeRange(doctorId, start, start.plusSeconds(1800)).get(0);
        assertEquals(com.medimitra.scheduling.domain.SlotStatus.OPEN, found.status());
        assertTrue(found.holdId() == null);
    }

    @Test
    void releaseIsANoOpWhenTheHoldIdDoesNotMatch() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID slotId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        repository.saveAll(List.of(Slot.open(slotId, doctorId, start, start.plusSeconds(1800))));
        UUID holdId = UUID.randomUUID();
        repository.tryHold(slotId, holdId, start.plusSeconds(600), start);

        repository.release(slotId, UUID.randomUUID());

        Slot found = repository.findByDoctorIdAndTimeRange(doctorId, start, start.plusSeconds(1800)).get(0);
        assertEquals(com.medimitra.scheduling.domain.SlotStatus.HELD, found.status());
    }

    @Test
    void markBookedTransitionsAHeldSlotToBookedWhenTheHoldIdMatches() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID slotId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        repository.saveAll(List.of(Slot.open(slotId, doctorId, start, start.plusSeconds(1800))));
        UUID holdId = UUID.randomUUID();
        repository.tryHold(slotId, holdId, start.plusSeconds(600), start);

        boolean booked = repository.markBooked(slotId, holdId);

        assertTrue(booked);
        Slot found = repository.findByDoctorIdAndTimeRange(doctorId, start, start.plusSeconds(1800)).get(0);
        assertEquals(com.medimitra.scheduling.domain.SlotStatus.BOOKED, found.status());
    }

    @Test
    void markBookedIsANoOpWhenTheHoldIdDoesNotMatch() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID slotId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        repository.saveAll(List.of(Slot.open(slotId, doctorId, start, start.plusSeconds(1800))));
        UUID holdId = UUID.randomUUID();
        repository.tryHold(slotId, holdId, start.plusSeconds(600), start);

        boolean booked = repository.markBooked(slotId, UUID.randomUUID());

        assertFalse(booked);
        Slot found = repository.findByDoctorIdAndTimeRange(doctorId, start, start.plusSeconds(1800)).get(0);
        assertEquals(com.medimitra.scheduling.domain.SlotStatus.HELD, found.status());
    }

    /**
     * Matches README section 10.3/10.4's guarantee: the atomic conditional {@code UPDATE} is the
     * only thing standing between two patients grabbing the same slot — exactly one of two
     * simultaneous callers must win. Runs the setup insert outside the test's own transaction
     * (which {@code @DataJpaTest} normally rolls back and never commits) so the two worker threads,
     * each on their own connection, can actually see the row.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void tryHoldAllowsExactlyOneOfTwoConcurrentCallersToClaimTheSameSlot() throws Exception {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID slotId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        repository.saveAll(List.of(Slot.open(slotId, UUID.randomUUID(), start, start.plusSeconds(1800))));

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        try {
            java.util.concurrent.Callable<Boolean> attempt = () -> {
                ready.countDown();
                go.await();
                boolean claimed = Boolean.TRUE.equals(transactionTemplate.execute(
                        status -> repository.tryHold(slotId, UUID.randomUUID(), start.plusSeconds(600), start)));
                if (claimed) {
                    successes.incrementAndGet();
                }
                return claimed;
            };
            java.util.List<java.util.concurrent.Future<Boolean>> futures =
                    java.util.List.of(executor.submit(attempt), executor.submit(attempt));
            ready.await();
            go.countDown();
            for (java.util.concurrent.Future<Boolean> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
            executor.shutdown();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        } catch (java.util.concurrent.ExecutionException e) {
            throw new AssertionError("worker thread failed", e.getCause());
        } finally {
            executor.shutdownNow();
        }

        assertEquals(1, successes.get());
    }
}
