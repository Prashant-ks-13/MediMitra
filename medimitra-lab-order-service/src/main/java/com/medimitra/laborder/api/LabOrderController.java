package com.medimitra.laborder.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.common.web.idempotency.Idempotent;
import com.medimitra.laborder.application.LabOrderService;
import com.medimitra.laborder.domain.LabOrder;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/lab-orders} — authorization for {@code book} is entirely {@code @RequiresConsent}
 * on {@link LabOrderService}, not checked here. {@code GET} is authenticated-only, not owner-gated
 * — same shape as Payment's {@code GET /payments/{id}}: it's the booking saga orchestrator's own
 * synchronous lookup (price snapshot, preferred method), not a patient-facing detail view.
 */
@RestController
@RequestMapping("/api/v1/lab-orders")
public class LabOrderController {

    private final LabOrderService service;

    public LabOrderController(LabOrderService service) {
        this.service = service;
    }

    @PostMapping
    @Idempotent
    @ResponseStatus(HttpStatus.CREATED)
    public LabOrderResponse book(@Valid @RequestBody BookLabOrderRequest request) {
        LabOrder labOrder = service.book(
                request.patientId(), currentPrincipal().subject().value(), request.labId(), request.testCodes(), request.collectionType(),
                request.collectionAt(), request.preferredMethod(), currentPrincipal().region());
        return LabOrderResponse.from(labOrder);
    }

    @GetMapping("/{id}")
    public LabOrderResponse get(@PathVariable UUID id) {
        return LabOrderResponse.from(service.getLabOrder(id));
    }

    @PostMapping("/{id}/cancel")
    public LabOrderResponse cancel(@PathVariable UUID id, @RequestBody(required = false) CancelLabOrderRequest request) {
        String reason = request == null ? null : request.reason();
        LabOrder cancelled = service.cancel(id, currentPrincipal().subject().value(), reason);
        return LabOrderResponse.from(cancelled);
    }

    /** Called by the booking saga orchestrator, not the patient — no {@code @RequiresConsent} here, the payment-verification check inside {@link LabOrderService#confirm} is the real guard. */
    @PostMapping("/{id}/confirm")
    public LabOrderResponse confirm(@PathVariable UUID id, @Valid @RequestBody ConfirmLabOrderRequest request) {
        LabOrder confirmed = service.confirm(id, request.paymentId());
        return LabOrderResponse.from(confirmed);
    }

    /** Called by the booking saga orchestrator on {@code payment.failed} — no {@code @RequiresConsent} here, same system-call shape as {@code confirm}. */
    @PostMapping("/{id}/payment-failed")
    public LabOrderResponse releaseForFailedPayment(@PathVariable UUID id, @RequestBody(required = false) CancelLabOrderRequest request) {
        String reason = request == null ? null : request.reason();
        LabOrder released = service.releaseForFailedPayment(id, reason);
        return LabOrderResponse.from(released);
    }

    private static AuthenticatedPrincipal currentPrincipal() {
        return (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
    }
}
