package com.medimitra.payment.infrastructure.persistence;

import com.medimitra.payment.application.port.ProcessedWebhookRepository;
import com.medimitra.payment.domain.ProviderType;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adapter: translates between the port and the package-private JPA entity. Self-registering via
 * {@code @Repository} — see {@code JpaPaymentRepository}'s Javadoc for why.
 */
@Repository
public class JpaProcessedWebhookRepository implements ProcessedWebhookRepository {

    private final ProcessedWebhookJpaRepository jpaRepository;

    public JpaProcessedWebhookRepository(ProcessedWebhookJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    public boolean tryMarkProcessed(ProviderType provider, String providerEventId, Instant receivedAt) {
        try {
            jpaRepository.saveAndFlush(new ProcessedWebhookJpaEntity(new ProcessedWebhookId(provider.name(), providerEventId), receivedAt));
            return true;
        } catch (DataIntegrityViolationException e) {
            return false;
        }
    }
}
