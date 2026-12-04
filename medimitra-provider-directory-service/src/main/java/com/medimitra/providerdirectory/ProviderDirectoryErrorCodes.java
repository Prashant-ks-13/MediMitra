package com.medimitra.providerdirectory;

import com.medimitra.common.core.error.ErrorCode;

/** Stable codes raised by this service, under the {@code PRV} service segment. */
public final class ProviderDirectoryErrorCodes {

    private ProviderDirectoryErrorCodes() {
    }

    public static final ErrorCode DOCTOR_NOT_FOUND = new ErrorCode("MM-PRV-404-DOCTOR_NOT_FOUND");
    /** Thrown when a caller who is not the doctor themselves tries to edit that doctor's profile (section 3.1 zero trust). */
    public static final ErrorCode NOT_THIS_DOCTOR = new ErrorCode("MM-PRV-403-NOT_THIS_DOCTOR");
    /** Thrown when {@code verify}/{@code reject} is called on a doctor who isn't (or no longer is) {@code PENDING}. */
    public static final ErrorCode NOT_PENDING_VERIFICATION = new ErrorCode("MM-PRV-409-NOT_PENDING_VERIFICATION");
    public static final ErrorCode CLINIC_NOT_FOUND = new ErrorCode("MM-PRV-404-CLINIC_NOT_FOUND");
    public static final ErrorCode LAB_NOT_FOUND = new ErrorCode("MM-PRV-404-LAB_NOT_FOUND");
    /** Thrown when a lab's catalogue already has an item with the given code (README section 11.8: codes are unique per lab). */
    public static final ErrorCode DUPLICATE_TEST_CODE = new ErrorCode("MM-PRV-409-DUPLICATE_TEST_CODE");
    /** Thrown when a {@code LabPanel} references a test code that doesn't exist (or isn't itself a plain test) in the same lab's catalogue. */
    public static final ErrorCode UNKNOWN_TEST_CODE = new ErrorCode("MM-PRV-404-UNKNOWN_TEST_CODE");
    /** Thrown when exactly one of {@code consultationFeeMinor}/{@code consultationFeeCurrency} is given — both or neither. */
    public static final ErrorCode INCONSISTENT_CONSULTATION_FEE = new ErrorCode("MM-PRV-400-INCONSISTENT_CONSULTATION_FEE");
}
