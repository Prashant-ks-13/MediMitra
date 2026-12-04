package com.medimitra.scheduling.application;

import com.medimitra.common.contracts.event.AppointmentBookedV1;
import com.medimitra.common.contracts.event.AppointmentCancelledV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.core.exception.SlotUnavailableException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PaymentVerificationClient;
import com.medimitra.common.security.RequiresConsent;
import com.medimitra.scheduling.SchedulingErrorCodes;
import com.medimitra.scheduling.application.port.AppointmentRepository;
import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.Appointment;
import com.medimitra.scheduling.domain.Slot;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code POST /appointments} and {@code POST /appointments/{id}/cancel}. {@code hold} always
 * checks {@code @RequiresConsent(action = "BOOK_ON_BEHALF")} — including for a patient booking
 * their own appointment, since Consent &amp; Access's {@code SelfAccessRule} already allows a
 * patient on their own data regardless of which action is asked, so this single check covers both
 * self-booking and caregiver booking-on-behalf without needing two code paths. CONFIRMED and
 * everything after it is deferred until Payment and the saga orchestrator it's deployed with exist
 * (README section 10.5) — this service only ever reaches {@code PENDING_PAYMENT}, {@code CANCELLED}
 * or {@code EXPIRED}.
 */
public class BookingService {

    private final SlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;
    private final Duration holdTtl;
    private final PaymentVerificationClient paymentVerificationClient;

    public BookingService(
            SlotRepository slotRepository,
            AppointmentRepository appointmentRepository,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            Duration holdTtl,
            PaymentVerificationClient paymentVerificationClient) {
        this.slotRepository = slotRepository;
        this.appointmentRepository = appointmentRepository;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
        this.holdTtl = holdTtl;
        this.paymentVerificationClient = paymentVerificationClient;
    }

    @RequiresConsent(action = "BOOK_ON_BEHALF", patientIdParam = "patientId")
    @Transactional
    public Appointment hold(UUID patientId, UUID bookedBy, UUID slotId, Region region, String mode, String preferredMethod) {
        Instant now = clockProvider.now();
        UUID holdId = idGenerator.newId();
        Instant heldUntil = now.plus(holdTtl);
        if (!slotRepository.tryHold(slotId, holdId, heldUntil, now)) {
            throw new SlotUnavailableException(SchedulingErrorCodes.SLOT_TAKEN, "slot " + slotId + " is not available");
        }
        Slot slot = slotRepository
                .findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException(SchedulingErrorCodes.APPOINTMENT_NOT_FOUND, "no slot " + slotId));
        Appointment appointment = Appointment.hold(idGenerator.newId(), slotId, holdId, patientId, bookedBy, mode, preferredMethod, region, now);
        appointmentRepository.save(appointment);
        eventPublisher.publish(EventEnvelope.<AppointmentBookedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("booked")
                .aggregateType("appointment")
                .aggregateId(appointment.id().toString())
                .region(region)
                .occurredAt(now)
                .producer("scheduling")
                .payload(new AppointmentBookedV1(appointment.id(), slotId, patientId, slot.doctorId(), bookedBy, mode, heldUntil, now))
                .build());
        return appointment;
    }

    /** {@code GET /appointments/{id}} — open to any authenticated caller, same reasoning as slot availability (not protected health data); the Booking Saga Orchestrator's own synchronous lookup for {@code preferredMethod}. */
    public Appointment getAppointment(UUID appointmentId) {
        return appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException(SchedulingErrorCodes.APPOINTMENT_NOT_FOUND, "no appointment " + appointmentId));
    }

    @Transactional
    public Appointment cancel(UUID appointmentId, UUID requestingUserId, Region region, String reason) {
        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException(SchedulingErrorCodes.APPOINTMENT_NOT_FOUND, "no appointment " + appointmentId));
        if (!appointment.bookedBy().equals(requestingUserId)) {
            throw new ConsentRequiredException(SchedulingErrorCodes.NOT_THE_BOOKER, "caller did not book appointment " + appointmentId);
        }
        if (appointment.isCancelled()) {
            throw new InvalidStateTransitionException(
                    SchedulingErrorCodes.ALREADY_CANCELLED, "appointment " + appointmentId + " is already cancelled");
        }
        if (appointment.isExpired()) {
            throw new InvalidStateTransitionException(SchedulingErrorCodes.HOLD_EXPIRED, "appointment " + appointmentId + "'s hold already expired");
        }
        Instant now = clockProvider.now();
        slotRepository.release(appointment.slotId(), appointment.holdId());
        Appointment cancelled = appointment.cancel(reason, now);
        appointmentRepository.save(cancelled);
        eventPublisher.publish(EventEnvelope.<AppointmentCancelledV1>builder()
                .eventId(idGenerator.newId())
                .eventType("cancelled")
                .aggregateType("appointment")
                .aggregateId(appointmentId.toString())
                .region(region)
                .occurredAt(now)
                .producer("scheduling")
                .payload(new AppointmentCancelledV1(appointmentId, requestingUserId, reason, now))
                .build());
        return cancelled;
    }

    /**
     * README section 10.5's {@code confirm(appointmentId, paymentId)} — called by the booking saga
     * orchestrator after it observes {@code payment.succeeded}, never trusted on the caller's token
     * alone: a real synchronous check against Payment that this {@code paymentId} is actually
     * {@code CAPTURED} and tied to this exact booking is required first, since this transition is
     * what lets a booking stand as paid. {@code markBooked} is attempted only after that check
     * passes, and can still fail if the hold expired (and was re-claimed or released) while the
     * check was in flight — see README section 10.5's {@code hold expired and slot taken} branch.
     */
    @Transactional
    public Appointment confirm(UUID appointmentId, UUID paymentId) {
        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException(SchedulingErrorCodes.APPOINTMENT_NOT_FOUND, "no appointment " + appointmentId));
        if (!appointment.isPendingPayment()) {
            throw new InvalidStateTransitionException(
                    SchedulingErrorCodes.NOT_PENDING_PAYMENT, "appointment " + appointmentId + " is not pending payment");
        }
        if (!paymentVerificationClient.isCaptured(paymentId, appointmentId)) {
            throw new ConflictException(SchedulingErrorCodes.PAYMENT_NOT_VERIFIED, "payment " + paymentId + " is not a verified capture for appointment " + appointmentId);
        }
        if (!slotRepository.markBooked(appointment.slotId(), appointment.holdId())) {
            throw new SlotUnavailableException(SchedulingErrorCodes.SLOT_TAKEN, "slot " + appointment.slotId() + "'s hold expired before payment was verified");
        }
        Appointment confirmed = appointment.confirm(clockProvider.now());
        appointmentRepository.save(confirmed);
        return confirmed;
    }

    /**
     * Called by {@code HoldExpiryJob} once a hold has timed out (README section 11.9's
     * {@code expireHold(AppointmentId)}). No-op if the appointment is no longer
     * {@code PENDING_PAYMENT} — it was already cancelled, or already expired by an earlier run.
     * Releases the slot regardless of the appointment's state: a stale/foreign {@code holdId} is
     * already a no-op on {@link SlotRepository#release}, so this stays safe even if the slot was
     * re-held by someone else in the meantime.
     */
    @Transactional
    public void expireHold(UUID appointmentId) {
        appointmentRepository.findById(appointmentId).ifPresent(appointment -> {
            if (!appointment.isPendingPayment()) {
                return;
            }
            slotRepository.release(appointment.slotId(), appointment.holdId());
            appointmentRepository.save(appointment.expire(clockProvider.now()));
        });
    }

    /**
     * Called by the booking saga orchestrator on {@code payment.failed} (README section 9: "release
     * the held slot, notify the user") — system-initiated, so unlike {@link #cancel} there is no
     * {@code requestingUserId} to check against {@code bookedBy}; the orchestrator's own service
     * token is the only caller this is wired to. No-op (idempotent, same shape as {@link #expireHold})
     * if the appointment is no longer {@code PENDING_PAYMENT} — it may already have been released by
     * a retried saga step or an unrelated cancel/expiry.
     */
    @Transactional
    public Appointment releaseForFailedPayment(UUID appointmentId, String reason) {
        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException(SchedulingErrorCodes.APPOINTMENT_NOT_FOUND, "no appointment " + appointmentId));
        if (!appointment.isPendingPayment()) {
            return appointment;
        }
        slotRepository.release(appointment.slotId(), appointment.holdId());
        Instant now = clockProvider.now();
        Appointment released = appointment.cancel(reason, now);
        appointmentRepository.save(released);
        eventPublisher.publish(EventEnvelope.<AppointmentCancelledV1>builder()
                .eventId(idGenerator.newId())
                .eventType("cancelled")
                .aggregateType("appointment")
                .aggregateId(appointmentId.toString())
                .region(appointment.region())
                .occurredAt(now)
                .producer("scheduling")
                .payload(new AppointmentCancelledV1(appointmentId, appointment.bookedBy(), reason, now))
                .build());
        return released;
    }
}
