package com.medimitra.consentaccess;

import com.medimitra.common.core.error.ErrorCode;

/** Stable codes raised by this service, under the {@code CON} service segment. */
public final class ConsentErrorCodes {

    private ConsentErrorCodes() {
    }

    public static final ErrorCode PATIENT_NOT_FOUND = new ErrorCode("MM-CON-404-PATIENT_NOT_FOUND");
    public static final ErrorCode CONSENT_NOT_FOUND = new ErrorCode("MM-CON-404-CONSENT_NOT_FOUND");
    /** Thrown when a caller who is not the patient themselves tries to grant/list/revoke their consents (section 3.1 zero trust). */
    public static final ErrorCode OWNER_ONLY = new ErrorCode("MM-CON-403-OWNER_ONLY");
    public static final ErrorCode INVALID_CONSENT = new ErrorCode("MM-CON-400-INVALID_CONSENT");
    public static final ErrorCode ALREADY_REVOKED = new ErrorCode("MM-CON-409-ALREADY_REVOKED");
}
