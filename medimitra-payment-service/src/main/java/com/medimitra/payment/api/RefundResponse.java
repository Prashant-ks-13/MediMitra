package com.medimitra.payment.api;

import com.medimitra.payment.domain.Refund;
import com.medimitra.payment.domain.RefundStatus;
import java.time.Instant;
import java.util.UUID;

public record RefundResponse(
        UUID id,
        UUID paymentId,
        String reasonRef,
        long amountMinor,
        RefundStatus status,
        String providerRefundId,
        String failureReason,
        Instant createdAt,
        Instant updatedAt) {

    public static RefundResponse from(Refund refund) {
        return new RefundResponse(
                refund.id(), refund.paymentId(), refund.reasonRef(), refund.amountMinor(), refund.status(), refund.providerRefundId(),
                refund.failureReason(), refund.createdAt(), refund.updatedAt());
    }
}
