package com.medimitra.payment.api;

import com.medimitra.common.core.Money;
import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.common.web.idempotency.Idempotent;
import com.medimitra.payment.application.PaymentService;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.Payment;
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

/** {@code /api/v1/payments} — called by the booking-saga orchestrator (or any future direct-booking flow) with a service token, never by a patient's client app directly (README section 10.5). */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping
    @Idempotent
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse create(@Valid @RequestBody CreatePaymentRequest request) {
        Payment payment = service.createPayment(
                new BookingRef(request.bookingType(), request.bookingId()), new Money(request.amountMinor(), request.currency()),
                currentPrincipal().region(), request.method());
        return PaymentResponse.from(payment);
    }

    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable UUID id) {
        return PaymentResponse.from(service.getPayment(id));
    }

    private static AuthenticatedPrincipal currentPrincipal() {
        return (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
    }
}
