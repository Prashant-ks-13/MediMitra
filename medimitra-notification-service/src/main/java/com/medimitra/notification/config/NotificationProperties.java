package com.medimitra.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code medimitra.notification.*}. */
@ConfigurationProperties(prefix = "medimitra.notification")
public class NotificationProperties {

    private final IdentityAccess identityAccess = new IdentityAccess();

    public IdentityAccess getIdentityAccess() {
        return identityAccess;
    }

    public static class IdentityAccess {
        private String baseUrl;
        private String audience;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getAudience() {
            return audience;
        }

        public void setAudience(String audience) {
            this.audience = audience;
        }
    }
}
