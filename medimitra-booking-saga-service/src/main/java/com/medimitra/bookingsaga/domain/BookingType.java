package com.medimitra.bookingsaga.domain;

/** Mirrors Payment's own {@code BookingType} — a separate local enum, not a shared import, per this project's hexagonal decoupling between services. */
public enum BookingType {
    APPOINTMENT,
    LAB_ORDER
}
