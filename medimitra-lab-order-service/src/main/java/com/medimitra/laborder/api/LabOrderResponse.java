package com.medimitra.laborder.api;

import com.medimitra.laborder.domain.LabOrder;
import com.medimitra.laborder.domain.LabOrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record LabOrderResponse(
        UUID id,
        UUID patientId,
        UUID bookedBy,
        UUID labId,
        List<LabOrderItemResponse> items,
        String collectionType,
        Instant collectionAt,
        long priceSnapshotMinor,
        String priceSnapshotCurrency,
        String preferredMethod,
        LabOrderStatus status,
        String cancelledReason,
        String sampleBarcode,
        String rejectionReason,
        List<ResultLineResponse> results,
        String lastAmendmentReason,
        Instant createdAt,
        Instant updatedAt) {

    public static LabOrderResponse from(LabOrder labOrder) {
        return new LabOrderResponse(
                labOrder.id(), labOrder.patientId(), labOrder.bookedBy(), labOrder.labId(),
                labOrder.items().stream().map(LabOrderItemResponse::from).toList(), labOrder.collectionType(), labOrder.collectionAt(),
                labOrder.priceSnapshot().amountMinor(), labOrder.priceSnapshot().currency(), labOrder.preferredMethod(), labOrder.status(),
                labOrder.cancelledReason(), labOrder.sampleBarcode(), labOrder.rejectionReason(),
                labOrder.results().stream().map(ResultLineResponse::from).toList(), labOrder.lastAmendmentReason(), labOrder.createdAt(),
                labOrder.updatedAt());
    }
}
