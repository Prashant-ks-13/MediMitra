package com.medimitra.payment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefundPolicyTest {

    private Payment capturedPayment(long capturedMinor) {
        return Payment
                .create(
                        UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                        ProviderType.RAZORPAY, Region.IN, Instant.parse("2026-01-05T09:00:00Z"))
                .markPending("order_abc", Instant.parse("2026-01-05T09:00:01Z"))
                .capture(capturedMinor, Instant.parse("2026-01-05T09:00:02Z"));
    }

    @Test
    void providerCancelledPolicyRefundsEverythingRefundable() {
        Payment payment = capturedPayment(50000);

        assertEquals(50000, new ProviderCancelledPolicy().amountFor(payment, CancellationContext.EMPTY));
    }

    @Test
    void systemErrorPolicyRefundsEverythingRefundable() {
        Payment payment = capturedPayment(50000);

        assertEquals(50000, new SystemErrorPolicy().amountFor(payment, CancellationContext.EMPTY));
    }

    @Test
    void noShowPolicyRefundsNothing() {
        Payment payment = capturedPayment(50000);

        assertEquals(0, new NoShowPolicy().amountFor(payment, CancellationContext.EMPTY));
    }

    @Test
    void tieredCancellationPolicyRefundsEverythingWellBeforeTheVisit() {
        Payment payment = capturedPayment(50000);
        RefundPolicy policy = new TieredCancellationPolicy();

        assertEquals(50000, policy.amountFor(payment, new CancellationContext(Duration.ofHours(72))));
    }

    @Test
    void tieredCancellationPolicyRefundsPartiallyInTheMiddleTier() {
        Payment payment = capturedPayment(50000);
        RefundPolicy policy = new TieredCancellationPolicy();

        assertEquals(25000, policy.amountFor(payment, new CancellationContext(Duration.ofHours(30))));
    }

    @Test
    void tieredCancellationPolicyRefundsNothingTooCloseToTheVisit() {
        Payment payment = capturedPayment(50000);
        RefundPolicy policy = new TieredCancellationPolicy();

        assertEquals(0, policy.amountFor(payment, new CancellationContext(Duration.ofHours(2))));
    }

    @Test
    void tieredCancellationPolicyRejectsMissingTimeBeforeVisit() {
        Payment payment = capturedPayment(50000);
        RefundPolicy policy = new TieredCancellationPolicy();

        assertThrows(IllegalArgumentException.class, () -> policy.amountFor(payment, CancellationContext.EMPTY));
    }

    @Test
    void resolverReturnsTheRegisteredPolicy() {
        ProviderCancelledPolicy providerCancelledPolicy = new ProviderCancelledPolicy();
        RefundPolicyResolver resolver = new RefundPolicyResolver(java.util.Map.of(RefundReason.PROVIDER_CANCELLED, providerCancelledPolicy));

        assertEquals(providerCancelledPolicy, resolver.resolve(RefundReason.PROVIDER_CANCELLED));
    }

    @Test
    void resolverRejectsAnUnregisteredReason() {
        RefundPolicyResolver resolver = new RefundPolicyResolver(java.util.Map.of());

        assertThrows(IllegalStateException.class, () -> resolver.resolve(RefundReason.NO_SHOW));
    }
}
