package com.medimitra.notification.domain;

import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** README section 9.8's sequence diagram ("notify lab and patient" on {@code lab_order.booked}) — lab-side notification is deferred, Provider Directory's {@code Lab} has no staff/contact modeled yet. */
public record LabOrderBookedMessage(UUID recipientUserId, Region region, UUID labOrderId, Instant bookedAt) implements Message {

    public static final String TEMPLATE_KEY = "lab-order-booked";

    @Override
    public String templateKey() {
        return TEMPLATE_KEY;
    }

    @Override
    public Map<String, Object> model() {
        return Map.of("labOrderId", labOrderId, "bookedAt", bookedAt);
    }
}
