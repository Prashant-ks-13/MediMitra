package com.medimitra.payment.infrastructure.persistence;

import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

/** README section 10.4's composite primary key {@code (provider, provider_event_id)}. */
@Embeddable
class ProcessedWebhookId implements Serializable {

    private String provider;
    private String providerEventId;

    protected ProcessedWebhookId() {
        // JPA
    }

    ProcessedWebhookId(String provider, String providerEventId) {
        this.provider = provider;
        this.providerEventId = providerEventId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProcessedWebhookId other)) {
            return false;
        }
        return Objects.equals(provider, other.provider) && Objects.equals(providerEventId, other.providerEventId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(provider, providerEventId);
    }
}
