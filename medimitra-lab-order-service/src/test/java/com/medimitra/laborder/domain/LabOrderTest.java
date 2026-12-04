package com.medimitra.laborder.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LabOrderTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private List<LabOrderItem> items() {
        return List.of(new LabOrderItem("CBC", "Complete Blood Count", new Money(5000, "INR")));
    }

    @Test
    void bookCreatesABookedLabOrder() {
        UUID id = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        UUID labId = UUID.randomUUID();

        LabOrder labOrder = LabOrder.book(id, patientId, patientId, labId, items(), "HOME", NOW.plusSeconds(3600), new Money(5000, "INR"), "UPI", Region.IN, NOW);

        assertEquals(LabOrderStatus.BOOKED, labOrder.status());
        assertTrue(labOrder.isBooked());
        assertNull(labOrder.cancelledReason());
        assertEquals(NOW, labOrder.createdAt());
        assertEquals(NOW, labOrder.updatedAt());
    }

    @Test
    void markPaidMovesToPaid() {
        LabOrder labOrder = LabOrder.book(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", null, new Money(5000, "INR"), null,
                Region.IN, NOW);

        LabOrder paid = labOrder.markPaid(NOW.plusSeconds(60));

        assertEquals(LabOrderStatus.PAID, paid.status());
        assertEquals(NOW, paid.createdAt());
        assertEquals(NOW.plusSeconds(60), paid.updatedAt());
    }

    @Test
    void cancelMovesToCancelledAndRecordsTheReason() {
        LabOrder labOrder = LabOrder.book(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", null, new Money(5000, "INR"), null,
                Region.IN, NOW);

        LabOrder cancelled = labOrder.cancel("patient request", NOW.plusSeconds(60));

        assertEquals(LabOrderStatus.CANCELLED, cancelled.status());
        assertEquals("patient request", cancelled.cancelledReason());
        assertTrue(cancelled.isCancelled());
    }

    @Test
    void isOwnedByComparesBookedBy() {
        UUID bookedBy = UUID.randomUUID();
        LabOrder labOrder = LabOrder.book(
                UUID.randomUUID(), UUID.randomUUID(), bookedBy, UUID.randomUUID(), items(), "HOME", null, new Money(5000, "INR"), null,
                Region.IN, NOW);

        assertTrue(labOrder.isOwnedBy(bookedBy));
        assertFalse(labOrder.isOwnedBy(UUID.randomUUID()));
    }
}
