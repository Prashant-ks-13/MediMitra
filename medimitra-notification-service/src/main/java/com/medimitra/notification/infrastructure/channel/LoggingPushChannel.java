package com.medimitra.notification.infrastructure.channel;

import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** DEV-ONLY logging stub — no real push provider (FCM/APNs) or device-token registry is wired up. */
public class LoggingPushChannel implements Channel {

    private static final Logger log = LoggerFactory.getLogger(LoggingPushChannel.class);

    @Override
    public ChannelType type() {
        return ChannelType.PUSH;
    }

    @Override
    public DeliveryResult send(Recipient recipient, RenderedContent content) {
        log.info("[DEV PUSH] would send to user {}", recipient.userId());
        return new DeliveryResult(ChannelType.PUSH, true, "logged");
    }
}
