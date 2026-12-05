package com.medimitra.bookingsaga.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code medimitra.booking-saga.*}. */
@ConfigurationProperties(prefix = "medimitra.booking-saga")
public class BookingSagaProperties {

    private final Scheduling scheduling = new Scheduling();
    private final LabOrder labOrder = new LabOrder();
    private final Payment payment = new Payment();
    private final ProviderDirectory providerDirectory = new ProviderDirectory();
    private final Pricing pricing = new Pricing();
    private final Recovery recovery = new Recovery();

    public Scheduling getScheduling() {
        return scheduling;
    }

    public LabOrder getLabOrder() {
        return labOrder;
    }

    public Payment getPayment() {
        return payment;
    }

    public ProviderDirectory getProviderDirectory() {
        return providerDirectory;
    }

    public Pricing getPricing() {
        return pricing;
    }

    public Recovery getRecovery() {
        return recovery;
    }

    public static class Scheduling {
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

    public static class LabOrder {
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

    public static class Payment {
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

    /** Fallback only now that Provider Directory has a real {@code consultationFee} — used when a doctor hasn't set one yet (README section 10.5). */
    public static class Pricing {
        private long amountMinor = 50_000;
        private String currency = "INR";
        private String method = "UPI";

        public long getAmountMinor() {
            return amountMinor;
        }

        public void setAmountMinor(long amountMinor) {
            this.amountMinor = amountMinor;
        }

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }

        public String getMethod() {
            return method;
        }

        public void setMethod(String method) {
            this.method = method;
        }
    }

    /** README section 10.6's "Orchestrator crashes mid-saga" — how long {@code PAYMENT_CREATED} can sit with no event before {@code SagaRecoveryJob} polls Payment directly. */
    public static class Recovery {
        private long stuckAfterSeconds = 300;

        public long getStuckAfterSeconds() {
            return stuckAfterSeconds;
        }

        public void setStuckAfterSeconds(long stuckAfterSeconds) {
            this.stuckAfterSeconds = stuckAfterSeconds;
        }
    }
}
