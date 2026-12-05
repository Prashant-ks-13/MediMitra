package com.medimitra.bookingsaga.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookingSagaTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");
    private static final Money AMOUNT = new Money(50_000, "INR");

    @Test
    void createStartsInPaymentCreatedStatus() {
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, UUID.randomUUID(), UUID.randomUUID(), AMOUNT, Region.IN, NOW);

        assertEquals(SagaStatus.PAYMENT_CREATED, saga.status());
        assertTrue(saga.isPaymentCreated());
        assertNull(saga.failureReason());
    }

    @Test
    void confirmMovesToConfirmedAndClearsFailureReason() {
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, UUID.randomUUID(), UUID.randomUUID(), AMOUNT, Region.IN, NOW);

        BookingSaga confirmed = saga.confirm(NOW.plusSeconds(30));

        assertEquals(SagaStatus.CONFIRMED, confirmed.status());
        assertNull(confirmed.failureReason());
        assertEquals(NOW.plusSeconds(30), confirmed.updatedAt());
    }

    @Test
    void failMovesToFailedAndRecordsTheReason() {
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, UUID.randomUUID(), UUID.randomUUID(), AMOUNT, Region.IN, NOW);

        BookingSaga failed = saga.fail("LATE_PAYMENT", NOW.plusSeconds(30));

        assertEquals(SagaStatus.FAILED, failed.status());
        assertEquals("LATE_PAYMENT", failed.failureReason());
    }

    @Test
    void createPreservesTheBookingType() {
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.LAB_ORDER, UUID.randomUUID(), UUID.randomUUID(), AMOUNT, Region.IN, NOW);

        assertEquals(BookingType.LAB_ORDER, saga.bookingType());
    }
}
