package com.medimitra.payment.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.payment.application.RefundService;
import com.medimitra.payment.domain.CancellationContext;
import com.medimitra.payment.domain.Refund;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/payments/{id}/refund} — a separate controller from {@link PaymentController} since {@code Refund} is its own aggregate (README section 11.11). */
@RestController
@RequestMapping("/api/v1/payments")
public class RefundController {

    private final RefundService service;

    public RefundController(RefundService service) {
        this.service = service;
    }

    @PostMapping("/{id}/refund")
    @ResponseStatus(HttpStatus.CREATED)
    public RefundResponse requestRefund(@PathVariable UUID id, @Valid @RequestBody RequestRefundRequest request) {
        CancellationContext context = request.hoursBeforeVisit() == null
                ? CancellationContext.EMPTY
                : new CancellationContext(Duration.ofHours(request.hoursBeforeVisit()));
        Refund refund = service.requestRefund(id, request.reason(), request.reasonRef(), context, currentPrincipal().region());
        return RefundResponse.from(refund);
    }

    private static AuthenticatedPrincipal currentPrincipal() {
        return (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
    }
}
