package com.medimitra.medicalrecords;

import com.medimitra.common.core.error.ErrorCode;

/** Stable codes raised by this service, under the {@code REC} service segment. */
public final class MedicalRecordsErrorCodes {

    private MedicalRecordsErrorCodes() {
    }

    public static final ErrorCode OBSERVATION_NOT_FOUND = new ErrorCode("MM-REC-404-OBSERVATION_NOT_FOUND");
}
