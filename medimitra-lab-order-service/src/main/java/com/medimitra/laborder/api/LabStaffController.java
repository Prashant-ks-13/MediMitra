package com.medimitra.laborder.api;

import com.medimitra.laborder.application.LabOrderService;
import com.medimitra.laborder.application.ResultPublishingService;
import com.medimitra.laborder.application.port.SignedResultPayload;
import com.medimitra.laborder.domain.LabOrder;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * README section 11.10's {@code LabStaffController} — collection, sample-tracking and result
 * publishing actions. Authorization is entirely {@code @PreAuthorize("hasRole('LAB_STAFF')")} on
 * {@link LabOrderService}/{@link ResultPublishingService}, not checked here, same split
 * {@link LabOrderController} already uses for {@code @RequiresConsent}.
 */
@RestController
@RequestMapping("/api/v1/lab-orders")
public class LabStaffController {

    private final LabOrderService service;
    private final ResultPublishingService resultPublishingService;

    public LabStaffController(LabOrderService service, ResultPublishingService resultPublishingService) {
        this.service = service;
        this.resultPublishingService = resultPublishingService;
    }

    @PostMapping("/{id}/collection")
    public LabOrderResponse assignCollection(@PathVariable UUID id, @Valid @RequestBody AssignCollectionRequest request) {
        LabOrder scheduled = service.assignCollection(id, request.collectionAt());
        return LabOrderResponse.from(scheduled);
    }

    @PostMapping("/{id}/sample")
    public LabOrderResponse markCollected(@PathVariable UUID id, @Valid @RequestBody MarkCollectedRequest request) {
        LabOrder collected = service.markCollected(id, request.sampleBarcode());
        return LabOrderResponse.from(collected);
    }

    @PostMapping("/{id}/sample/receive")
    public LabOrderResponse receiveSample(@PathVariable UUID id) {
        LabOrder processing = service.receiveSample(id);
        return LabOrderResponse.from(processing);
    }

    @PostMapping("/{id}/sample/reject")
    public LabOrderResponse rejectSample(@PathVariable UUID id, @Valid @RequestBody RejectSampleRequest request) {
        LabOrder rejected = service.rejectSample(id, request.reason());
        return LabOrderResponse.from(rejected);
    }

    @PostMapping("/{id}/results")
    public LabOrderResponse publishResults(@PathVariable UUID id, @Valid @RequestBody PublishResultsRequest request) {
        LabOrder published = resultPublishingService.publish(id, new SignedResultPayload(request.payloadJson(), request.signatureBase64()));
        return LabOrderResponse.from(published);
    }

    @PostMapping("/{id}/results/amend")
    public LabOrderResponse amendResults(@PathVariable UUID id, @Valid @RequestBody AmendResultsRequest request) {
        LabOrder amended = resultPublishingService.amend(
                id, new SignedResultPayload(request.payloadJson(), request.signatureBase64()), request.reason());
        return LabOrderResponse.from(amended);
    }
}
