package com.medimitra.payment.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.payment.domain.ProviderType;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as Scheduling's {@code JpaSlotRepositoryTest} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaProcessedWebhookRepositoryTest.TestConfig.class)
class JpaProcessedWebhookRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private ProcessedWebhookJpaRepository jpaRepository;

    @Test
    void tryMarkProcessedSucceedsOnTheFirstDelivery() {
        JpaProcessedWebhookRepository repository = new JpaProcessedWebhookRepository(jpaRepository);

        assertTrue(repository.tryMarkProcessed(ProviderType.RAZORPAY, "evt-1", Instant.parse("2026-01-05T09:00:00Z")));
    }

    @Test
    void tryMarkProcessedFailsOnARepeatedDelivery() {
        JpaProcessedWebhookRepository repository = new JpaProcessedWebhookRepository(jpaRepository);
        repository.tryMarkProcessed(ProviderType.RAZORPAY, "evt-1", Instant.parse("2026-01-05T09:00:00Z"));

        boolean second = repository.tryMarkProcessed(ProviderType.RAZORPAY, "evt-1", Instant.parse("2026-01-05T09:00:01Z"));

        assertFalse(second);
    }

    @Test
    void tryMarkProcessedTreatsDifferentProvidersWithTheSameEventIdAsDistinct() {
        JpaProcessedWebhookRepository repository = new JpaProcessedWebhookRepository(jpaRepository);
        repository.tryMarkProcessed(ProviderType.RAZORPAY, "evt-shared", Instant.parse("2026-01-05T09:00:00Z"));

        boolean stripeDelivery = repository.tryMarkProcessed(ProviderType.STRIPE, "evt-shared", Instant.parse("2026-01-05T09:00:00Z"));

        assertTrue(stripeDelivery);
    }
}
