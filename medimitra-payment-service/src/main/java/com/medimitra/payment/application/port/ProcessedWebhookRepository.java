package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.ProviderType;
import java.time.Instant;

/**
 * README section 10.3 point 7/10.4: {@code processed_webhook}'s dedupe is the INSERT itself — the
 * first insert for a {@code (provider, providerEventId)} pair wins; a duplicate makes
 * {@link #tryMarkProcessed} return {@code false} rather than throwing, so the caller can simply
 * skip re-processing.
 */
public interface ProcessedWebhookRepository {

    boolean tryMarkProcessed(ProviderType provider, String providerEventId, Instant receivedAt);
}
