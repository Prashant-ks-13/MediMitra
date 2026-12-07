package com.medimitra.notification.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationChannelFactoryTest {

    private record FakeChannel(ChannelType type) implements Channel {
        @Override
        public DeliveryResult send(Recipient recipient, RenderedContent content) {
            return new DeliveryResult(type, true, "fake");
        }
    }

    @Test
    void forPreferenceReturnsTheMatchingChannel() {
        Channel email = new FakeChannel(ChannelType.EMAIL);
        Channel sms = new FakeChannel(ChannelType.SMS);
        NotificationChannelFactory factory = new NotificationChannelFactory(List.of(email, sms));

        assertEquals(email, factory.forPreference(ChannelType.EMAIL));
        assertEquals(sms, factory.forPreference(ChannelType.SMS));
    }

    @Test
    void forPreferenceThrowsWhenNoChannelIsRegisteredForIt() {
        NotificationChannelFactory factory = new NotificationChannelFactory(List.of(new FakeChannel(ChannelType.EMAIL)));

        assertThrows(IllegalStateException.class, () -> factory.forPreference(ChannelType.PUSH));
    }
}
