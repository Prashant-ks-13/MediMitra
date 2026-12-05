package com.medimitra.laborder;

import com.medimitra.common.core.error.ErrorCode;

/** Stable codes raised by this service, under the {@code LAB} service segment. */
public final class LabOrderErrorCodes {

    private LabOrderErrorCodes() {
    }

    public static final ErrorCode LAB_ORDER_NOT_FOUND = new ErrorCode("MM-LAB-404-LAB_ORDER_NOT_FOUND");
    /** Thrown when a caller who did not book the lab order tries to cancel it (section 3.1 zero trust). */
    public static final ErrorCode NOT_THE_BOOKER = new ErrorCode("MM-LAB-403-NOT_THE_BOOKER");
    public static final ErrorCode ALREADY_CANCELLED = new ErrorCode("MM-LAB-409-ALREADY_CANCELLED");
    /** Thrown when {@code confirm} is called on a lab order that isn't (or no longer is) {@code BOOKED}. */
    public static final ErrorCode NOT_BOOKED = new ErrorCode("MM-LAB-409-NOT_BOOKED");
    /** Thrown when {@code BookingService.confirm}'s synchronous check with Payment finds no real captured payment for this booking. */
    public static final ErrorCode PAYMENT_NOT_VERIFIED = new ErrorCode("MM-LAB-409-PAYMENT_NOT_VERIFIED");
    /** Thrown when a booking requests a test code that isn't in the lab's catalogue. */
    public static final ErrorCode UNKNOWN_TEST_CODE = new ErrorCode("MM-LAB-404-UNKNOWN_TEST_CODE");
    /** Thrown when {@code assignCollection} is called on a lab order that is neither {@code PAID} nor {@code RECOLLECTION_NEEDED}. */
    public static final ErrorCode NOT_READY_FOR_COLLECTION = new ErrorCode("MM-LAB-409-NOT_READY_FOR_COLLECTION");
    /** Thrown when {@code markCollected} is called on a lab order that isn't {@code COLLECTION_SCHEDULED}. */
    public static final ErrorCode NOT_COLLECTION_SCHEDULED = new ErrorCode("MM-LAB-409-NOT_COLLECTION_SCHEDULED");
    /** Thrown when {@code receiveSample}/{@code rejectSample} is called on a lab order that isn't {@code SAMPLE_COLLECTED}. */
    public static final ErrorCode NOT_SAMPLE_COLLECTED = new ErrorCode("MM-LAB-409-NOT_SAMPLE_COLLECTED");
}
