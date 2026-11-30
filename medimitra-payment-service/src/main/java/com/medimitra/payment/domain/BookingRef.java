package com.medimitra.payment.domain;

import java.util.Objects;
import java.util.UUID;

/** Opaque reference to whatever booking a {@link Payment} is for — Payment never looks up the booking itself, only records against it. */
public record BookingRef(BookingType type, UUID id) {

    public BookingRef {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
    }
}
