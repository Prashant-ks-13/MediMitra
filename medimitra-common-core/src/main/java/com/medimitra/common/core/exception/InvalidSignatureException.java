package com.medimitra.common.core.exception;

import com.medimitra.common.core.error.ErrorCode;

import java.util.Map;

/** A cryptographic signature over a payload (not an access token — see {@link TokenTamperedException} for that) failed verification. */
public class InvalidSignatureException extends SecurityViolationException {

    public InvalidSignatureException(ErrorCode errorCode, String message) {
        this(errorCode, message, Map.of());
    }

    public InvalidSignatureException(ErrorCode errorCode, String message, Map<String, Object> details) {
        super(errorCode, message, details, null);
    }

    @Override
    public int httpStatus() {
        return 409;
    }
}
