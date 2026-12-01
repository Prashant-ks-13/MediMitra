package com.medimitra.payment.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import org.springframework.data.domain.Persistable;

/**
 * Package-private: nothing outside this package should ever touch a JPA entity directly — see
 * {@link JpaProcessedWebhookRepository}. Implements {@link Persistable} with {@code isNew()}
 * always {@code true} — these rows are insert-only, never updated, so {@code save()} must always
 * {@code persist()} rather than Spring Data's default merge-if-id-present heuristic (which would
 * silently upsert instead of throwing on a genuine duplicate, defeating the dedupe).
 */
@Entity
@Table(name = "processed_webhook")
class ProcessedWebhookJpaEntity implements Persistable<ProcessedWebhookId> {

    @EmbeddedId
    private ProcessedWebhookId id;

    @Column(nullable = false)
    private Instant receivedAt;

    protected ProcessedWebhookJpaEntity() {
        // JPA
    }

    ProcessedWebhookJpaEntity(ProcessedWebhookId id, Instant receivedAt) {
        this.id = id;
        this.receivedAt = receivedAt;
    }

    @Override
    public ProcessedWebhookId getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return true;
    }
}
