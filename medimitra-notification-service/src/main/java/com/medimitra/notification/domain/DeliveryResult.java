package com.medimitra.notification.domain;

/** What a {@code Channel} reports back after attempting delivery. Every channel today is a logging stub, so {@code success} is always {@code true} and {@code detail} is never more than an internal note. */
public record DeliveryResult(ChannelType channel, boolean success, String detail) {
}
