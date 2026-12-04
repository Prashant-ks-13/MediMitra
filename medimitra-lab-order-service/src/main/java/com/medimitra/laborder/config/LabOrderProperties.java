package com.medimitra.laborder.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code medimitra.lab-order.*}. */
@ConfigurationProperties(prefix = "medimitra.lab-order")
public class LabOrderProperties {

    private final ProviderDirectory providerDirectory = new ProviderDirectory();

    public ProviderDirectory getProviderDirectory() {
        return providerDirectory;
    }

    public static class ProviderDirectory {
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
