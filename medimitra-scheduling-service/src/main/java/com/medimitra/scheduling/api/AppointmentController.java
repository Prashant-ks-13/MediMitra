package com.medimitra.scheduling.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.common.web.idempotency.Idempotent;
import com.medimitra.scheduling.application.BookingService;
import com.medimitra.scheduling.domain.Appointment;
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

/** {@code /api/v1/appointments} — authorization for {@code book} is entirely {@code @RequiresConsent} on {@link BookingService}, not checked here; {@code GET} is open to any authenticated caller (not protected health data). */
@RestController
@RequestMapping("/api/v1/appointments")
public class AppointmentController {

    private final BookingService service;

    public AppointmentController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    @Idempotent
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse book(@Valid @RequestBody BookAppointmentRequest request) {
        Appointment appointment = service.hold(
                request.patientId(), currentPrincipal().subject().value(), request.slotId(), currentPrincipal().region(), request.mode(),
                request.preferredMethod());
        return AppointmentResponse.from(appointment);
    }

    /** The Booking Saga Orchestrator's own synchronous lookup for {@code preferredMethod} (README section 10.5's pricing/method lookup pattern). */
    @GetMapping("/{id}")
    public AppointmentResponse get(@PathVariable UUID id) {
        return AppointmentResponse.from(service.getAppointment(id));
    }

    @PostMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable UUID id, @RequestBody(required = false) CancelAppointmentRequest request) {
        String reason = request == null ? null : request.reason();
        Appointment cancelled = service.cancel(id, currentPrincipal().subject().value(), currentPrincipal().region(), reason);
        return AppointmentResponse.from(cancelled);
    }

    /** Called by the booking saga orchestrator, not the patient — no {@code @RequiresConsent} here, the payment-verification check inside {@link BookingService#confirm} is the real guard. */
    @PostMapping("/{id}/confirm")
    public AppointmentResponse confirm(@PathVariable UUID id, @Valid @RequestBody ConfirmAppointmentRequest request) {
        Appointment confirmed = service.confirm(id, request.paymentId());
        return AppointmentResponse.from(confirmed);
    }

    /**
     * Called by the booking saga orchestrator on {@code payment.failed} to release the held slot
     * immediately rather than waiting for {@code HoldExpiryJob}'s hold-TTL window — no
     * {@code @RequiresConsent} here, same system-call shape as {@code confirm}.
     */
    @PostMapping("/{id}/payment-failed")
    public AppointmentResponse releaseForFailedPayment(@PathVariable UUID id, @RequestBody(required = false) CancelAppointmentRequest request) {
        String reason = request == null ? null : request.reason();
        Appointment released = service.releaseForFailedPayment(id, reason);
        return AppointmentResponse.from(released);
    }

    private static AuthenticatedPrincipal currentPrincipal() {
        return (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
    }
}
