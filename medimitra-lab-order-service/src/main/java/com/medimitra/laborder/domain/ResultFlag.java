package com.medimitra.laborder.domain;

/** README section 11.9's {@code Observation.flag} — mirrored here since Lab Order mints and signs-off results before Medical Records ever sees them. */
public enum ResultFlag {
    NORMAL,
    LOW,
    HIGH,
    CRITICAL
}
