package com.medimitra.payment.config;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code medimitra.payment.routing.*} — region name (IN/EU/US) to provider name (RAZORPAY/STRIPE/ADYEN). */
@ConfigurationProperties(prefix = "medimitra.payment.routing")
public class PaymentRoutingProperties {

    private Map<String, String> byRegion = Map.of();

    public Map<String, String> getByRegion() {
        return byRegion;
    }

    public void setByRegion(Map<String, String> byRegion) {
        this.byRegion = byRegion;
    }
}
