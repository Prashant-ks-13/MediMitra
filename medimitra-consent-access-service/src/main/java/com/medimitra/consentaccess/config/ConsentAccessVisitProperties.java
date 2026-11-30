package com.medimitra.consentaccess.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code medimitra.consent-access.visit.*}. */
@ConfigurationProperties(prefix = "medimitra.consent-access.visit")
public class ConsentAccessVisitProperties {

    /** How long a doctor's auto-granted access lasts after check-in (README section 9.7: "visit window"). */
    private long windowHours = 24;

    public long getWindowHours() {
        return windowHours;
    }

    public void setWindowHours(long windowHours) {
        this.windowHours = windowHours;
    }
}
