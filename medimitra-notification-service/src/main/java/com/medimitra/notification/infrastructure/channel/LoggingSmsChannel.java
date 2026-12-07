package com.medimitra.notification.infrastructure.channel;

import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** DEV-ONLY logging stub — no real SMS gateway is wired up, and no phone number is modeled on any account yet anywhere in this codebase, so a real implementation has nothing to address a message to even once a provider is chosen. */
public class LoggingSmsChannel implements Channel {

    private static final Logger log = LoggerFactory.getLogger(LoggingSmsChannel.class);

    @Override
    public ChannelType type() {
        return ChannelType.SMS;
    }

    @Override
    public DeliveryResult send(Recipient recipient, RenderedContent content) {
        log.info("[DEV SMS] would send to user {}", recipient.userId());
        return new DeliveryResult(ChannelType.SMS, true, "logged");
    }
}
