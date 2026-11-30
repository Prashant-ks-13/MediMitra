package com.medimitra.scheduling;

import com.medimitra.common.core.error.ErrorCode;

/** Stable codes raised by this service, under the {@code SCH} service segment. */
public final class SchedulingErrorCodes {

    private SchedulingErrorCodes() {
    }

    public static final ErrorCode AVAILABILITY_TEMPLATE_NOT_FOUND = new ErrorCode("MM-SCH-404-AVAILABILITY_TEMPLATE_NOT_FOUND");
    /** Thrown when a caller who is not the doctor themselves tries to manage that doctor's schedule (section 3.1 zero trust). */
    public static final ErrorCode NOT_THIS_DOCTOR = new ErrorCode("MM-SCH-403-NOT_THIS_DOCTOR");
}
