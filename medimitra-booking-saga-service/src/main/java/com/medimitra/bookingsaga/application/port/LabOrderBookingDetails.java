package com.medimitra.bookingsaga.application.port;

import com.medimitra.common.core.Money;

/** {@code priceSnapshot} is Lab Order's own authoritative price, already resolved from the catalogue at booking time — unlike an appointment, there is no separate pricing source to fall back to. */
public record LabOrderBookingDetails(Money priceSnapshot, String preferredMethod) {
}
