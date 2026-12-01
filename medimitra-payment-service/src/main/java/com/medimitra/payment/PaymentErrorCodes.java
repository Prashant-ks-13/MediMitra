package com.medimitra.payment;

import com.medimitra.common.core.error.ErrorCode;

/** Stable codes raised by this service, under the {@code PAY} service segment. */
public final class PaymentErrorCodes {

    private PaymentErrorCodes() {
    }

    public static final ErrorCode PAYMENT_NOT_FOUND = new ErrorCode("MM-PAY-404-PAYMENT_NOT_FOUND");
    /** README section 10.1/10.4: one live payment per booking, backstopped by a DB unique index. */
    public static final ErrorCode LIVE_PAYMENT_ALREADY_EXISTS = new ErrorCode("MM-PAY-409-LIVE_PAYMENT_ALREADY_EXISTS");
    public static final ErrorCode PROVIDER_CALL_FAILED = new ErrorCode("MM-PAY-502-PROVIDER_CALL_FAILED");
    public static final ErrorCode PROVIDER_UNAVAILABLE = new ErrorCode("MM-PAY-503-PROVIDER_UNAVAILABLE");
    /** README section 10.2's {@code WebhookVerifier}: signature didn't check out, or the notification body was malformed. */
    public static final ErrorCode WEBHOOK_SIGNATURE_INVALID = new ErrorCode("MM-PAY-401-WEBHOOK_SIGNATURE_INVALID");
    /** Refunds are only requestable against a {@code CAPTURED}/{@code PARTIALLY_REFUNDED} payment. */
    public static final ErrorCode PAYMENT_NOT_REFUNDABLE = new ErrorCode("MM-PAY-409-PAYMENT_NOT_REFUNDABLE");
    /** README section 10.1/10.4: {@code UNIQUE(payment_id, reason_ref)} — each refund issued once. */
    public static final ErrorCode REFUND_ALREADY_EXISTS = new ErrorCode("MM-PAY-409-REFUND_ALREADY_EXISTS");
}
