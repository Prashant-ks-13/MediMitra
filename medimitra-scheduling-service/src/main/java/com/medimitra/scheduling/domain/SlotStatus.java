package com.medimitra.scheduling.domain;

/** A {@link Slot}'s lifecycle state. {@code HELD}/{@code BOOKED} are introduced by the hold-and-cancel feature; only {@code OPEN} is reachable here. */
public enum SlotStatus {
    OPEN,
    HELD,
    BOOKED
}
