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
}
