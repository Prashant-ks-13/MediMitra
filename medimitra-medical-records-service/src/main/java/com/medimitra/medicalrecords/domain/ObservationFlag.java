package com.medimitra.medicalrecords.domain;

/**
 * Where an {@link Observation}'s value sits relative to its reference range. Deliberately has no
 * {@code CRITICAL} value — a distinct critical threshold isn't modeled here (README section 9.1
 * ERD only has {@code ref_low}/{@code ref_high}); critical-threshold alerting is AI Insights'
 * job (section 12.6's state diagram), not Medical Records'.
 */
public enum ObservationFlag {
    NORMAL,
    LOW,
    HIGH
}
