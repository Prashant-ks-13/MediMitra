package com.medimitra.laborder.domain;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * README section 11.10's {@code LabOrder}. {@code bookedBy} may differ from {@code patientId} (a
 * caregiver booking on a patient's behalf, same consent-gated pattern as Scheduling's
 * {@code Appointment}) but only {@code bookedBy} may cancel what they booked. {@code items}/
 * {@code priceSnapshot} are resolved once from Provider Directory's lab catalogue at booking time
 * and never re-priced afterward. {@code collectionAt} is the patient's own requested collection
 * time at booking; {@link #scheduleCollection} (lab staff, this branch) overwrites it with the
 * actual assigned slot. {@code preferredMethod} mirrors Scheduling's own optional payment-method
 * choice, read by the Booking Saga Orchestrator the same way. {@code region} is captured once at
 * creation for the same reason Scheduling's {@code Appointment.region} is. {@code sampleBarcode}
 * and {@code rejectionReason} are set by {@link #collect} and {@link #rejectSample} respectively —
 * each holds only the latest value, same "last one wins, no history" choice already made for
 * {@code cancelledReason}. {@code results}/{@code lastAmendmentReason} are set by
 * {@link #publishResults}/{@link #amendResults}: unlike every other transition here, {@code AMENDED}
 * is a real resting status (not a momentary pass-through) because a result can be amended again —
 * {@link #canAmend} accepts both {@code RESULTS_PUBLISHED} and {@code AMENDED}. Pure domain object
 * — no Spring, JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record LabOrder(
        UUID id,
        UUID patientId,
        UUID bookedBy,
        UUID labId,
        List<LabOrderItem> items,
        String collectionType,
        Instant collectionAt,
        Money priceSnapshot,
        String preferredMethod,
        Region region,
        LabOrderStatus status,
        String cancelledReason,
        String sampleBarcode,
        String rejectionReason,
        List<ResultLine> results,
        String lastAmendmentReason,
        Instant createdAt,
        Instant updatedAt) {

    public LabOrder {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(bookedBy, "bookedBy");
        Objects.requireNonNull(labId, "labId");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(collectionType, "collectionType");
        Objects.requireNonNull(priceSnapshot, "priceSnapshot");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(results, "results");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        items = List.copyOf(items);
        results = List.copyOf(results);
    }

    public static LabOrder book(
            UUID id,
            UUID patientId,
            UUID bookedBy,
            UUID labId,
            List<LabOrderItem> items,
            String collectionType,
            Instant collectionAt,
            Money priceSnapshot,
            String preferredMethod,
            Region region,
            Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.BOOKED, null, null, null, List.of(), null, now, now);
    }

    public LabOrder markPaid(Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.PAID, cancelledReason, sampleBarcode, rejectionReason, results, lastAmendmentReason, createdAt, now);
    }

    public LabOrder cancel(String reason, Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.CANCELLED, reason, sampleBarcode, rejectionReason, results, lastAmendmentReason, createdAt, now);
    }

    /** README section 12.3: {@code PAID|RECOLLECTION_NEEDED --> COLLECTION_SCHEDULED}, lab staff assigning a phlebotomist or walk-in slot. */
    public LabOrder scheduleCollection(Instant assignedCollectionAt, Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, assignedCollectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.COLLECTION_SCHEDULED, cancelledReason, sampleBarcode, rejectionReason, results, lastAmendmentReason, createdAt,
                now);
    }

    /** README section 12.3: {@code COLLECTION_SCHEDULED --> SAMPLE_COLLECTED}, the sample is physically taken. */
    public LabOrder collect(String barcode, Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.SAMPLE_COLLECTED, cancelledReason, barcode, rejectionReason, results, lastAmendmentReason, createdAt, now);
    }

    /** README section 12.3: {@code SAMPLE_COLLECTED --> PROCESSING}, the lab accepts the sample it received. */
    public LabOrder startProcessing(Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.PROCESSING, cancelledReason, sampleBarcode, rejectionReason, results, lastAmendmentReason, createdAt, now);
    }

    /** README section 12.3: {@code SAMPLE_COLLECTED --> RECOLLECTION_NEEDED}, the lab rejects what it received (e.g. hemolyzed, insufficient volume). */
    public LabOrder rejectSample(String reason, Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.RECOLLECTION_NEEDED, cancelledReason, sampleBarcode, reason, results, lastAmendmentReason, createdAt, now);
    }

    /** README section 12.3: {@code PROCESSING --> RESULTS_PUBLISHED}, the lab's first signed results for this order. */
    public LabOrder publishResults(List<ResultLine> publishedResults, Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.RESULTS_PUBLISHED, cancelledReason, sampleBarcode, rejectionReason, publishedResults, lastAmendmentReason,
                createdAt, now);
    }

    /** README section 12.3: {@code RESULTS_PUBLISHED|AMENDED --> AMENDED}, the lab correcting a result it already published. */
    public LabOrder amendResults(List<ResultLine> correctedResults, String reason, Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.AMENDED, cancelledReason, sampleBarcode, rejectionReason, correctedResults, reason, createdAt, now);
    }

    public boolean isBooked() {
        return status == LabOrderStatus.BOOKED;
    }

    public boolean isCancelled() {
        return status == LabOrderStatus.CANCELLED;
    }

    public boolean canScheduleCollection() {
        return status == LabOrderStatus.PAID || status == LabOrderStatus.RECOLLECTION_NEEDED;
    }

    public boolean isCollectionScheduled() {
        return status == LabOrderStatus.COLLECTION_SCHEDULED;
    }

    public boolean isSampleCollected() {
        return status == LabOrderStatus.SAMPLE_COLLECTED;
    }

    public boolean isProcessing() {
        return status == LabOrderStatus.PROCESSING;
    }

    public boolean canAmend() {
        return status == LabOrderStatus.RESULTS_PUBLISHED || status == LabOrderStatus.AMENDED;
    }

    public boolean isOwnedBy(UUID requestingUserId) {
        return bookedBy.equals(requestingUserId);
    }
}
