package com.medimitra.payment.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.payment.domain.Refund;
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
@ContextConfiguration(classes = JpaRefundRepositoryTest.TestConfig.class)
class JpaRefundRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private RefundJpaRepository jpaRepository;

    @Test
    void savePersistsEveryFieldAndFindByIdReturnsIt() {
        JpaRefundRepository repository = new JpaRefundRepository(jpaRepository);
        Refund refund = Refund.request(UUID.randomUUID(), UUID.randomUUID(), "PROVIDER_CANCELLED:booking-1", 50000, Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(refund);

        Optional<Refund> found = repository.findById(refund.id());

        assertTrue(found.isPresent());
        assertEquals(refund, found.get());
    }

    @Test
    void saveOverwritesAnExistingRefundOnSucceed() {
        JpaRefundRepository repository = new JpaRefundRepository(jpaRepository);
        Refund requested = Refund.request(UUID.randomUUID(), UUID.randomUUID(), "PROVIDER_CANCELLED:booking-1", 50000, Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(requested);

        Refund succeeded = requested
                .approve(Instant.parse("2026-01-05T09:00:01Z"))
                .submit(Instant.parse("2026-01-05T09:00:02Z"))
                .succeed("rfnd_abc", Instant.parse("2026-01-05T09:00:03Z"));
        repository.save(succeeded);

        Refund found = repository.findById(requested.id()).orElseThrow();
        assertEquals(succeeded, found);
        assertEquals("rfnd_abc", found.providerRefundId());
    }

    @Test
    void existsByPaymentIdAndReasonRefIsTrueOnceSaved() {
        JpaRefundRepository repository = new JpaRefundRepository(jpaRepository);
        UUID paymentId = UUID.randomUUID();
        Refund refund = Refund.request(UUID.randomUUID(), paymentId, "PROVIDER_CANCELLED:booking-1", 50000, Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(refund);

        assertTrue(repository.existsByPaymentIdAndReasonRef(paymentId, "PROVIDER_CANCELLED:booking-1"));
        assertFalse(repository.existsByPaymentIdAndReasonRef(paymentId, "OTHER_REF"));
    }

    @Test
    void findByIdReturnsEmptyWhenNoSuchRefundExists() {
        JpaRefundRepository repository = new JpaRefundRepository(jpaRepository);

        assertFalse(repository.findById(UUID.randomUUID()).isPresent());
    }

    @Test
    void findStaleSubmittedReturnsOnlySubmittedUpdatedBeforeTheThreshold() {
        JpaRefundRepository repository = new JpaRefundRepository(jpaRepository);
        Instant staleUpdatedAt = Instant.parse("2026-01-05T09:00:00Z");
        Instant freshUpdatedAt = Instant.parse("2026-01-05T09:20:00Z");
        Refund staleSubmitted = Refund
                .request(UUID.randomUUID(), UUID.randomUUID(), "ref-1", 50000, staleUpdatedAt)
                .approve(staleUpdatedAt)
                .submit(staleUpdatedAt);
        Refund freshSubmitted = Refund
                .request(UUID.randomUUID(), UUID.randomUUID(), "ref-2", 50000, freshUpdatedAt)
                .approve(freshUpdatedAt)
                .submit(freshUpdatedAt);
        Refund staleSucceeded = Refund
                .request(UUID.randomUUID(), UUID.randomUUID(), "ref-3", 50000, staleUpdatedAt)
                .approve(staleUpdatedAt)
                .submit(staleUpdatedAt)
                .succeed("rfnd_x", staleUpdatedAt);
        repository.save(staleSubmitted);
        repository.save(freshSubmitted);
        repository.save(staleSucceeded);

        java.util.List<Refund> found = repository.findStaleSubmitted(Instant.parse("2026-01-05T09:10:00Z"));

        assertEquals(1, found.size());
        assertEquals(staleSubmitted.id(), found.get(0).id());
    }
}
