package com.medimitra.notification.domain;

/** README section 11.12's {@code Channel} implementations, named as the capability rather than the class — also doubles as a recipient's channel preference. */
public enum ChannelType {
    SMS,
    EMAIL,
    WHATSAPP,
    PUSH
}
