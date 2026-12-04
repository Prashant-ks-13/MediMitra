package com.medimitra.scheduling.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AppointmentTest {

    @Test
    void holdCreatesAPendingPaymentAppointment() {
        UUID id = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();
        UUID holdId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        UUID bookedBy = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-05T09:00:00Z");

        Appointment appointment = Appointment.hold(id, slotId, holdId, patientId, bookedBy, "VIDEO", "UPI", Region.IN, now);

        assertEquals(AppointmentStatus.PENDING_PAYMENT, appointment.status());
        assertEquals("UPI", appointment.preferredMethod());
        assertNull(appointment.cancelledReason());
        assertEquals(now, appointment.createdAt());
        assertEquals(now, appointment.updatedAt());
        assertFalse(appointment.isCancelled());
    }

    @Test
    void cancelMovesToCancelledAndKeepsTheOriginalHoldAndCreatedAt() {
        Instant createdAt = Instant.parse("2026-01-05T09:00:00Z");
        Instant cancelledAt = Instant.parse("2026-01-05T09:05:00Z");
        Appointment appointment = Appointment.hold(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN, createdAt);

        Appointment cancelled = appointment.cancel("patient request", cancelledAt);

        assertEquals(AppointmentStatus.CANCELLED, cancelled.status());
        assertEquals("patient request", cancelled.cancelledReason());
        assertEquals(createdAt, cancelled.createdAt());
        assertEquals(cancelledAt, cancelled.updatedAt());
        assertEquals(appointment.holdId(), cancelled.holdId());
        assertTrue(cancelled.isCancelled());
    }

    @Test
    void expireMovesToExpiredAndKeepsTheOriginalHoldAndCreatedAt() {
        Instant createdAt = Instant.parse("2026-01-05T09:00:00Z");
        Instant expiredAt = Instant.parse("2026-01-05T09:10:00Z");
        Appointment appointment = Appointment.hold(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN, createdAt);

        Appointment expired = appointment.expire(expiredAt);

        assertEquals(AppointmentStatus.EXPIRED, expired.status());
        assertNull(expired.cancelledReason());
        assertEquals(createdAt, expired.createdAt());
        assertEquals(expiredAt, expired.updatedAt());
        assertEquals(appointment.holdId(), expired.holdId());
        assertTrue(expired.isExpired());
        assertFalse(expired.isPendingPayment());
    }

    @Test
    void confirmMovesToConfirmedAndKeepsTheOriginalHoldAndCreatedAt() {
        Instant createdAt = Instant.parse("2026-01-05T09:00:00Z");
        Instant confirmedAt = Instant.parse("2026-01-05T09:02:00Z");
        Appointment appointment = Appointment.hold(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN, createdAt);

        Appointment confirmed = appointment.confirm(confirmedAt);

        assertEquals(AppointmentStatus.CONFIRMED, confirmed.status());
        assertNull(confirmed.cancelledReason());
        assertEquals(createdAt, confirmed.createdAt());
        assertEquals(confirmedAt, confirmed.updatedAt());
        assertEquals(appointment.holdId(), confirmed.holdId());
    }
}
