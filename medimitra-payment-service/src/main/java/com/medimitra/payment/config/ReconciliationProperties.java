package com.medimitra.payment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code medimitra.payment.reconciliation.*}. */
@ConfigurationProperties(prefix = "medimitra.payment.reconciliation")
public class ReconciliationProperties {

    /** README section 10.9: how long a payment/refund may sit pending before it's considered stale enough to re-query. */
    private long staleThresholdMinutes = 15;

    public long getStaleThresholdMinutes() {
        return staleThresholdMinutes;
    }

    public void setStaleThresholdMinutes(long staleThresholdMinutes) {
        this.staleThresholdMinutes = staleThresholdMinutes;
    }
}
