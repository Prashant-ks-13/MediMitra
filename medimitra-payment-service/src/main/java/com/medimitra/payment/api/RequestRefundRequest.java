package com.medimitra.payment.api;

import com.medimitra.payment.domain.RefundReason;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** {@code hoursBeforeVisit} is only required for {@link RefundReason#PATIENT_CANCELLED} — {@code TieredCancellationPolicy} fails loudly if it's missing. */
public record RequestRefundRequest(@NotNull RefundReason reason, @NotBlank String reasonRef, Long hoursBeforeVisit) {
}
