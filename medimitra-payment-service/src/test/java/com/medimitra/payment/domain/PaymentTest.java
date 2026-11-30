package com.medimitra.payment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentTest {

    @Test
    void createStartsAsCreatedWithNoProviderPaymentIdYet() {
        UUID id = UUID.randomUUID();
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());
        Money amount = new Money(50000, "INR");
        Instant now = Instant.parse("2026-01-05T09:00:00Z");

        Payment payment = Payment.create(id, booking, amount, ProviderType.RAZORPAY, Region.IN, now);

        assertEquals(PaymentStatus.CREATED, payment.status());
        assertNull(payment.providerPaymentId());
        assertEquals(0, payment.version());
        assertEquals(0, payment.capturedMinor());
        assertEquals(0, payment.refundedMinor());
        assertEquals(now, payment.createdAt());
        assertEquals(now, payment.updatedAt());
    }

    @Test
    void markPendingSetsTheProviderPaymentIdAndBumpsVersion() {
        UUID id = UUID.randomUUID();
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());
        Money amount = new Money(50000, "INR");
        Instant createdAt = Instant.parse("2026-01-05T09:00:00Z");
        Instant pendingAt = Instant.parse("2026-01-05T09:00:01Z");
        Payment created = Payment.create(id, booking, amount, ProviderType.RAZORPAY, Region.IN, createdAt);

        Payment pending = created.markPending("order_abc123", pendingAt);

        assertEquals(PaymentStatus.PENDING, pending.status());
        assertEquals("order_abc123", pending.providerPaymentId());
        assertEquals(1, pending.version());
        assertEquals(createdAt, pending.createdAt());
        assertEquals(pendingAt, pending.updatedAt());
    }
}
