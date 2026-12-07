package com.medimitra.notification.infrastructure.channel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Region;
import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Every channel is a DEV-ONLY logging stub — this just proves each one reports its own type and a successful delivery. */
class LoggingChannelsTest {

    private final Recipient recipient = new Recipient(UUID.randomUUID(), "patient@example.com", Region.IN);
    private final RenderedContent content = new RenderedContent("subject", "body");

    @Test
    void smsChannelReportsItsTypeAndSucceeds() {
        assertDelivers(new LoggingSmsChannel(), ChannelType.SMS);
    }

    @Test
    void emailChannelReportsItsTypeAndSucceeds() {
        assertDelivers(new LoggingEmailChannel(), ChannelType.EMAIL);
    }

    @Test
    void whatsAppChannelReportsItsTypeAndSucceeds() {
        assertDelivers(new LoggingWhatsAppChannel(), ChannelType.WHATSAPP);
    }

    @Test
    void pushChannelReportsItsTypeAndSucceeds() {
        assertDelivers(new LoggingPushChannel(), ChannelType.PUSH);
    }

    private void assertDelivers(Channel channel, ChannelType expectedType) {
        assertEquals(expectedType, channel.type());
        DeliveryResult result = channel.send(recipient, content);
        assertEquals(expectedType, result.channel());
        assertTrue(result.success());
    }
}
