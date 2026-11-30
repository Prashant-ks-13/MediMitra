package com.medimitra.payment.domain;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One payment against a {@link BookingRef} — never a patient directly; Payment is its own bounded
 * context and only ever talks to its direct collaborators (README section 3.2). {@code region} is
 * captured once at creation from the caller's own token, the same pattern used for Medical
 * Records' {@code Encounter}/Scheduling's {@code Appointment}. Pure domain object — no Spring, JPA
 * or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record Payment(
        UUID id,
        BookingRef booking,
        Money amount,
        long capturedMinor,
        long refundedMinor,
        ProviderType provider,
        String providerPaymentId,
        PaymentStatus status,
        Region region,
        long version,
        Instant createdAt,
        Instant updatedAt) {

    public Payment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(booking, "booking");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static Payment create(UUID id, BookingRef booking, Money amount, ProviderType provider, Region region, Instant now) {
        return new Payment(id, booking, amount, 0L, 0L, provider, null, PaymentStatus.CREATED, region, 0, now, now);
    }

    /**
     * README section 10.8: {@code CREATED --> PENDING}, once the provider has created an intent
     * for this payment. Callers (currently only {@code PaymentService.createPayment}, always
     * immediately after {@link #create}) are responsible for only calling this on a
     * {@code CREATED} payment — same convention as Scheduling's {@code Appointment}: transition
     * guards that react to a caller's mistake live in the application layer, not here.
     */
    public Payment markPending(String providerPaymentId, Instant now) {
        return new Payment(
                id, booking, amount, capturedMinor, refundedMinor, provider, providerPaymentId, PaymentStatus.PENDING, region, version + 1,
                createdAt, now);
    }
}
