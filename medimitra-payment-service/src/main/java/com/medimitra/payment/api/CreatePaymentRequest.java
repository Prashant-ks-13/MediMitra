package com.medimitra.payment.api;

import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record CreatePaymentRequest(
        @NotNull BookingType bookingType,
        @NotNull UUID bookingId,
        @Positive long amountMinor,
        @NotBlank String currency,
        @NotNull PaymentMethod method) {
}
