package com.medimitra.notification.infrastructure.template;

import com.medimitra.notification.application.port.TemplateRenderer;
import com.medimitra.notification.domain.RenderedContent;
import java.util.Map;

/**
 * No real i18n/locale-file engine (Thymeleaf, MessageSource, etc.) is wired up yet — each template
 * is a single hardcoded English format string with {@code {placeholder}} substitution from the
 * message's own model map. Registered templates grow alongside each new {@code Message} type.
 */
public class SimpleTemplateRenderer implements TemplateRenderer {

    private static final Map<String, String> SUBJECTS = Map.of(
            "appointment-booked", "Your appointment is confirmed",
            "lab-order-booked", "Your lab test booking is confirmed");

    private static final Map<String, String> BODIES = Map.of(
            "appointment-booked", "Appointment {appointmentId} is confirmed, booked at {bookedAt}.",
            "lab-order-booked", "Lab order {labOrderId} is confirmed, booked at {bookedAt}.");

    @Override
    public RenderedContent render(String templateKey, Map<String, Object> model) {
        String subject = SUBJECTS.get(templateKey);
        String bodyTemplate = BODIES.get(templateKey);
        if (subject == null || bodyTemplate == null) {
            throw new IllegalStateException("no template registered for key " + templateKey);
        }
        return new RenderedContent(subject, substitute(bodyTemplate, model));
    }

    private static String substitute(String template, Map<String, Object> model) {
        String result = template;
        for (Map.Entry<String, Object> entry : model.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", String.valueOf(entry.getValue()));
        }
        return result;
    }
}
