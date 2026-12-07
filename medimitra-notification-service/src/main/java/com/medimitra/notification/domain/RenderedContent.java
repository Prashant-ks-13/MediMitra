package com.medimitra.notification.domain;

import java.util.Objects;

/** Output of {@code TemplateRenderer.render} — {@code subject} is ignored by channels that have no concept of one (SMS/WhatsApp/push). */
public record RenderedContent(String subject, String body) {

    public RenderedContent {
        Objects.requireNonNull(body, "body");
    }
}
