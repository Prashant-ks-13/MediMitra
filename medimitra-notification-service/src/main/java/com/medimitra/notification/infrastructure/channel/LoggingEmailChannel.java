package com.medimitra.notification.infrastructure.channel;

import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** DEV-ONLY logging stub — no real email provider (SES/SendGrid/etc.) is wired up. Never logs the recipient's email or the rendered body, only the userId, matching this codebase's never-log-PII posture ({@code PiiMaskingRequestLoggingFilter}). */
public class LoggingEmailChannel implements Channel {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailChannel.class);

    @Override
    public ChannelType type() {
        return ChannelType.EMAIL;
    }

    @Override
    public DeliveryResult send(Recipient recipient, RenderedContent content) {
        log.info("[DEV EMAIL] would send to user {}: subject=\"{}\"", recipient.userId(), content.subject());
        return new DeliveryResult(ChannelType.EMAIL, true, "logged");
    }
}
