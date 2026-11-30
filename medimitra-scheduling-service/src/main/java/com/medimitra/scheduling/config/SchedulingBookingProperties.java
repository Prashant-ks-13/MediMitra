package com.medimitra.scheduling.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code medimitra.scheduling.booking.*}. */
@ConfigurationProperties(prefix = "medimitra.scheduling.booking")
public class SchedulingBookingProperties {

    /** README section 10.5: "atomic slot hold (10 min)". */
    private long holdTtlSeconds = 600;

    public long getHoldTtlSeconds() {
        return holdTtlSeconds;
    }

    public void setHoldTtlSeconds(long holdTtlSeconds) {
        this.holdTtlSeconds = holdTtlSeconds;
    }
}
