package com.medimitra.notification.application.port;

import com.medimitra.notification.domain.RenderedContent;
import java.util.Map;

/**
 * README section 11.12's {@code TemplateRenderer} — deliberately without the diagram's
 * {@code Locale} parameter: no real i18n/locale-file infrastructure exists yet anywhere in this
 * codebase, so every template is single-language for v1.
 */
public interface TemplateRenderer {

    RenderedContent render(String templateKey, Map<String, Object> model);
}
