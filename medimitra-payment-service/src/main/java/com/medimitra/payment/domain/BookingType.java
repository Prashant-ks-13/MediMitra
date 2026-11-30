package com.medimitra.payment.domain;

/** What kind of booking a {@link Payment} is for. {@code LAB_ORDER} is not reachable yet — Lab Order doesn't exist — but is modeled now so adding it later needs no change to {@link Payment} itself (open/closed, README section 3.3). */
public enum BookingType {
    APPOINTMENT,
    LAB_ORDER
}
