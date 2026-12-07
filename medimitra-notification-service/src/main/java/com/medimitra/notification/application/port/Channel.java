package com.medimitra.notification.application.port;

import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;

/** README section 11.12's {@code Channel} — one per delivery mechanism (SMS/Email/WhatsApp/Push). */
public interface Channel {

    ChannelType type();

    DeliveryResult send(Recipient recipient, RenderedContent content);
}
