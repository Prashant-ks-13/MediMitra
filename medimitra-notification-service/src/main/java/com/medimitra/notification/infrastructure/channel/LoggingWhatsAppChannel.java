package com.medimitra.notification.infrastructure.channel;

import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** DEV-ONLY logging stub — same no-phone-number gap as {@link LoggingSmsChannel}, no real WhatsApp Business API account is wired up. */
public class LoggingWhatsAppChannel implements Channel {

    private static final Logger log = LoggerFactory.getLogger(LoggingWhatsAppChannel.class);

    @Override
    public ChannelType type() {
        return ChannelType.WHATSAPP;
    }

    @Override
    public DeliveryResult send(Recipient recipient, RenderedContent content) {
        log.info("[DEV WHATSAPP] would send to user {}", recipient.userId());
        return new DeliveryResult(ChannelType.WHATSAPP, true, "logged");
    }
}
