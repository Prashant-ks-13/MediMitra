package com.medimitra.scheduling.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        Appointment appointment = Appointment.hold(id, slotId, holdId, patientId, bookedBy, "VIDEO", now);

        assertEquals(AppointmentStatus.PENDING_PAYMENT, appointment.status());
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
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", createdAt);

        Appointment cancelled = appointment.cancel("patient request", cancelledAt);

        assertEquals(AppointmentStatus.CANCELLED, cancelled.status());
        assertEquals("patient request", cancelled.cancelledReason());
        assertEquals(createdAt, cancelled.createdAt());
        assertEquals(cancelledAt, cancelled.updatedAt());
        assertEquals(appointment.holdId(), cancelled.holdId());
        assertTrue(cancelled.isCancelled());
    }
}
