package com.medimitra.scheduling;

import com.medimitra.common.core.error.ErrorCode;

/** Stable codes raised by this service, under the {@code SCH} service segment. */
public final class SchedulingErrorCodes {

    private SchedulingErrorCodes() {
    }

    public static final ErrorCode AVAILABILITY_TEMPLATE_NOT_FOUND = new ErrorCode("MM-SCH-404-AVAILABILITY_TEMPLATE_NOT_FOUND");
    /** Thrown when a caller who is not the doctor themselves tries to manage that doctor's schedule (section 3.1 zero trust). */
    public static final ErrorCode NOT_THIS_DOCTOR = new ErrorCode("MM-SCH-403-NOT_THIS_DOCTOR");
    /** README section 10.4's example code, verbatim: the atomic conditional slot claim matched 0 rows. */
    public static final ErrorCode SLOT_TAKEN = new ErrorCode("MM-SCH-409-SLOT_TAKEN");
    public static final ErrorCode APPOINTMENT_NOT_FOUND = new ErrorCode("MM-SCH-404-APPOINTMENT_NOT_FOUND");
    /** Thrown when a caller who is not who booked the appointment tries to cancel it. */
    public static final ErrorCode NOT_THE_BOOKER = new ErrorCode("MM-SCH-403-NOT_THE_BOOKER");
    public static final ErrorCode ALREADY_CANCELLED = new ErrorCode("MM-SCH-409-ALREADY_CANCELLED");
    /** Thrown when a caller tries to cancel an appointment whose hold already timed out (README section 12.2's {@code EXPIRED}). */
    public static final ErrorCode HOLD_EXPIRED = new ErrorCode("MM-SCH-409-HOLD_EXPIRED");
    /** Thrown when {@code BookingService.confirm}'s synchronous check with Payment finds no real captured payment for this booking. */
    public static final ErrorCode PAYMENT_NOT_VERIFIED = new ErrorCode("MM-SCH-409-PAYMENT_NOT_VERIFIED");
    /** Thrown when {@code confirm} is called on an appointment that isn't (or no longer is) {@code PENDING_PAYMENT}. */
    public static final ErrorCode NOT_PENDING_PAYMENT = new ErrorCode("MM-SCH-409-NOT_PENDING_PAYMENT");
}
