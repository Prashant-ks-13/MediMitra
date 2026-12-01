package com.medimitra.payment.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaProcessedWebhookRepository} should talk to Spring Data directly. */
interface ProcessedWebhookJpaRepository extends JpaRepository<ProcessedWebhookJpaEntity, ProcessedWebhookId> {
}
