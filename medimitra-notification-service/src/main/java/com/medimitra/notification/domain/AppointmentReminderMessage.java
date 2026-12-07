package com.medimitra.notification.domain;

import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** README section 11.12's {@code AppointmentReminderMessage} — triggered by {@code appointment.booked} (the booking confirmation; a real time-based reminder job is not yet built). */
public record AppointmentReminderMessage(UUID recipientUserId, Region region, UUID appointmentId, Instant bookedAt) implements Message {

    public static final String TEMPLATE_KEY = "appointment-booked";

    @Override
    public String templateKey() {
        return TEMPLATE_KEY;
    }

    @Override
    public Map<String, Object> model() {
        return Map.of("appointmentId", appointmentId, "bookedAt", bookedAt);
    }
}
