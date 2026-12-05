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
    void scheduleCollectionMovesToCollectionScheduledAndSetsTheAssignedSlot() {
        LabOrder paid = LabOrder
                .book(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", NOW, new Money(5000, "INR"), null, Region.IN, NOW)
                .markPaid(NOW);
        Instant assignedSlot = NOW.plusSeconds(7200);

        LabOrder scheduled = paid.scheduleCollection(assignedSlot, NOW.plusSeconds(60));

        assertEquals(LabOrderStatus.COLLECTION_SCHEDULED, scheduled.status());
        assertEquals(assignedSlot, scheduled.collectionAt());
        assertTrue(scheduled.isCollectionScheduled());
    }

    @Test
    void canScheduleCollectionIsTrueForPaidAndRecollectionNeeded() {
        LabOrder paid = LabOrder
                .book(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", NOW, new Money(5000, "INR"), null, Region.IN, NOW)
                .markPaid(NOW);
        LabOrder recollectionNeeded = paid
                .scheduleCollection(NOW, NOW)
                .collect("BC-1", NOW)
                .rejectSample("hemolyzed", NOW);

        assertTrue(paid.canScheduleCollection());
        assertTrue(recollectionNeeded.canScheduleCollection());
        assertFalse(recollectionNeeded.isSampleCollected());
    }

    @Test
    void collectMovesToSampleCollectedAndRecordsTheBarcode() {
        LabOrder scheduled = LabOrder
                .book(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", NOW, new Money(5000, "INR"), null, Region.IN, NOW)
                .markPaid(NOW)
                .scheduleCollection(NOW, NOW);

        LabOrder collected = scheduled.collect("BC-123", NOW.plusSeconds(60));

        assertEquals(LabOrderStatus.SAMPLE_COLLECTED, collected.status());
        assertEquals("BC-123", collected.sampleBarcode());
        assertTrue(collected.isSampleCollected());
    }

    @Test
    void startProcessingMovesToProcessing() {
        LabOrder collected = LabOrder
                .book(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", NOW, new Money(5000, "INR"), null, Region.IN, NOW)
                .markPaid(NOW)
                .scheduleCollection(NOW, NOW)
                .collect("BC-1", NOW);

        LabOrder processing = collected.startProcessing(NOW.plusSeconds(60));

        assertEquals(LabOrderStatus.PROCESSING, processing.status());
    }

    @Test
    void rejectSampleMovesToRecollectionNeededAndRecordsTheReason() {
        LabOrder collected = LabOrder
                .book(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", NOW, new Money(5000, "INR"), null, Region.IN, NOW)
                .markPaid(NOW)
                .scheduleCollection(NOW, NOW)
                .collect("BC-1", NOW);

        LabOrder rejected = collected.rejectSample("insufficient volume", NOW.plusSeconds(60));

        assertEquals(LabOrderStatus.RECOLLECTION_NEEDED, rejected.status());
        assertEquals("insufficient volume", rejected.rejectionReason());
    }

    @Test
    void publishResultsMovesToResultsPublishedAndStoresTheLines() {
        LabOrder processing = LabOrder
                .book(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", NOW, new Money(5000, "INR"), null, Region.IN, NOW)
                .markPaid(NOW)
                .scheduleCollection(NOW, NOW)
                .collect("BC-1", NOW)
                .startProcessing(NOW);
        List<ResultLine> results = List.of(new ResultLine(UUID.randomUUID(), "CBC", 13.5, "g/dL", "12.0-15.5", ResultFlag.NORMAL));

        LabOrder published = processing.publishResults(results, NOW.plusSeconds(60));

        assertEquals(LabOrderStatus.RESULTS_PUBLISHED, published.status());
        assertEquals(results, published.results());
        assertTrue(published.canAmend());
    }

    @Test
    void amendResultsMovesToAmendedAndRecordsTheReason() {
        List<ResultLine> original = List.of(new ResultLine(UUID.randomUUID(), "CBC", 13.5, "g/dL", "12.0-15.5", ResultFlag.NORMAL));
        LabOrder published = LabOrder
                .book(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items(), "HOME", NOW, new Money(5000, "INR"), null, Region.IN, NOW)
                .markPaid(NOW)
                .scheduleCollection(NOW, NOW)
                .collect("BC-1", NOW)
                .startProcessing(NOW)
                .publishResults(original, NOW);
        List<ResultLine> corrected =
                List.of(new ResultLine(original.get(0).observationId(), "CBC", 11.0, "g/dL", "12.0-15.5", ResultFlag.LOW));

        LabOrder amended = published.amendResults(corrected, "transcription error", NOW.plusSeconds(60));

        assertEquals(LabOrderStatus.AMENDED, amended.status());
        assertEquals(corrected, amended.results());
        assertEquals("transcription error", amended.lastAmendmentReason());
        assertTrue(amended.canAmend());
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
