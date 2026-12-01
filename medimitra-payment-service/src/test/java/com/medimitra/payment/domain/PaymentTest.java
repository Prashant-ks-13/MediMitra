package com.medimitra.payment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    private Payment pendingPayment() {
        return Payment
                .create(UUID.randomUUID(), new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                        ProviderType.RAZORPAY, Region.IN, Instant.parse("2026-01-05T09:00:00Z"))
                .markPending("order_abc123", Instant.parse("2026-01-05T09:00:01Z"));
    }

    @Test
    void authorizeMovesToAuthorized() {
        Payment pending = pendingPayment();

        Payment authorized = pending.authorize(Instant.parse("2026-01-05T09:00:02Z"));

        assertEquals(PaymentStatus.AUTHORIZED, authorized.status());
        assertFalse(authorized.isTerminal());
    }

    @Test
    void captureMovesToCapturedAndRecordsTheCapturedAmount() {
        Payment pending = pendingPayment();

        Payment captured = pending.capture(50000, Instant.parse("2026-01-05T09:00:02Z"));

        assertEquals(PaymentStatus.CAPTURED, captured.status());
        assertEquals(50000, captured.capturedMinor());
        assertFalse(captured.isTerminal());
    }

    @Test
    void failMovesToFailedAndRecordsTheReason() {
        Payment pending = pendingPayment();

        Payment failed = pending.fail("card_declined", Instant.parse("2026-01-05T09:00:02Z"));

        assertEquals(PaymentStatus.FAILED, failed.status());
        assertEquals("card_declined", failed.failureReason());
        assertTrue(failed.isTerminal());
    }

    @Test
    void createdAndPendingAreNotTerminal() {
        Payment pending = pendingPayment();

        assertFalse(pending.isTerminal());
    }

    @Test
    void applyRefundMovesToPartiallyRefundedWhenLessThanCapturedIsRefunded() {
        Payment captured = pendingPayment().capture(50000, Instant.parse("2026-01-05T09:00:02Z"));

        Payment refunded = captured.applyRefund(20000, Instant.parse("2026-01-05T09:00:03Z"));

        assertEquals(PaymentStatus.PARTIALLY_REFUNDED, refunded.status());
        assertEquals(20000, refunded.refundedMinor());
        assertEquals(30000, refunded.refundableMinor());
    }

    @Test
    void applyRefundMovesToRefundedWhenTheFullCapturedAmountIsRefunded() {
        Payment captured = pendingPayment().capture(50000, Instant.parse("2026-01-05T09:00:02Z"));

        Payment refunded = captured.applyRefund(50000, Instant.parse("2026-01-05T09:00:03Z"));

        assertEquals(PaymentStatus.REFUNDED, refunded.status());
        assertEquals(0, refunded.refundableMinor());
        assertTrue(refunded.isTerminal());
    }
}
