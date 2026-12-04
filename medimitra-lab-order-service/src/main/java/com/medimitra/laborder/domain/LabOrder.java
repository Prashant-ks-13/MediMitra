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
 * time at booking — lab staff can confirm or move it later via {@code scheduleCollection} (a
 * later branch). {@code preferredMethod} mirrors Scheduling's own optional payment-method choice,
 * read by the Booking Saga Orchestrator the same way. {@code region} is captured once at creation
 * for the same reason Scheduling's {@code Appointment.region} is. Pure domain object — no Spring,
 * JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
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
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        items = List.copyOf(items);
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
                LabOrderStatus.BOOKED, null, now, now);
    }

    public LabOrder markPaid(Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.PAID, null, createdAt, now);
    }

    public LabOrder cancel(String reason, Instant now) {
        return new LabOrder(
                id, patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                LabOrderStatus.CANCELLED, reason, createdAt, now);
    }

    public boolean isBooked() {
        return status == LabOrderStatus.BOOKED;
    }

    public boolean isCancelled() {
        return status == LabOrderStatus.CANCELLED;
    }

    public boolean isOwnedBy(UUID requestingUserId) {
        return bookedBy.equals(requestingUserId);
    }
}
