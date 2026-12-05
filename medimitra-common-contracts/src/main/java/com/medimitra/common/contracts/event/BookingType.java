package com.medimitra.common.contracts.event;

/** Which kind of booking a saga/payment event is for; same discriminator role as {@link ProviderType}. */
public enum BookingType {
    APPOINTMENT,
    LAB_ORDER
}
