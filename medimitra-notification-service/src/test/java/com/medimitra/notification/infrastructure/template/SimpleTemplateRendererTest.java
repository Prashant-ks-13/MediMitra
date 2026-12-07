package com.medimitra.notification.infrastructure.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.notification.domain.RenderedContent;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SimpleTemplateRendererTest {

    private final SimpleTemplateRenderer renderer = new SimpleTemplateRenderer();

    @Test
    void renderSubstitutesModelValuesIntoTheBody() {
        UUID appointmentId = UUID.randomUUID();

        RenderedContent content = renderer.render("appointment-booked", Map.of("appointmentId", appointmentId, "bookedAt", "2026-01-05T09:00:00Z"));

        assertEquals("Your appointment is confirmed", content.subject());
        assertEquals("Appointment " + appointmentId + " is confirmed, booked at 2026-01-05T09:00:00Z.", content.body());
    }

    @Test
    void renderThrowsForAnUnregisteredTemplateKey() {
        assertThrows(IllegalStateException.class, () -> renderer.render("no-such-template", Map.of()));
    }
}
