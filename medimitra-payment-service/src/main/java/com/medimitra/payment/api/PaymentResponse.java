package com.medimitra.payment.api;

import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.PaymentStatus;
import com.medimitra.payment.domain.ProviderType;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        BookingType bookingType,
        UUID bookingId,
        long amountMinor,
        String currency,
        long capturedMinor,
        long refundedMinor,
        ProviderType provider,
        String providerPaymentId,
        PaymentStatus status,
        String failureReason,
        Instant createdAt,
        Instant updatedAt) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.id(), payment.booking().type(), payment.booking().id(), payment.amount().amountMinor(),
                payment.amount().currency(), payment.capturedMinor(), payment.refundedMinor(), payment.provider(),
                payment.providerPaymentId(), payment.status(), payment.failureReason(), payment.createdAt(), payment.updatedAt());
    }
}
