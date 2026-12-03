package com.medimitra.bookingsaga.application;

import com.medimitra.bookingsaga.application.port.ConfirmRejectedException;
import com.medimitra.bookingsaga.application.port.PaymentClient;
import com.medimitra.bookingsaga.application.port.SagaRepository;
import com.medimitra.bookingsaga.application.port.SchedulingClient;
import com.medimitra.bookingsaga.domain.BookingSaga;
import com.medimitra.common.contracts.event.AppointmentBookedV1;
import com.medimitra.common.contracts.event.BookingFailedV1;
import com.medimitra.common.contracts.event.PaymentFailedV1;
import com.medimitra.common.contracts.event.PaymentSucceededV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import java.time.Instant;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * README section 3.3/10.5's {@code BookingSagaOrchestrator} — coordinates Scheduling and Payment,
 * neither of which knows the other exists: the happy path (create payment, confirm on success),
 * the "late payment" compensation branch (hold expired before the confirm call could land), and
 * {@code payment.failed} (README section 9).
 */
public class BookingSagaOrchestrator {

    private static final String LATE_PAYMENT_REASON = "LATE_PAYMENT";
    private static final String PAYMENT_FAILED_REASON = "PAYMENT_FAILED";

    private final SagaRepository sagaRepository;
    private final PaymentClient paymentClient;
    private final SchedulingClient schedulingClient;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;
    private final Money placeholderAmount;
    private final String placeholderMethod;

    public BookingSagaOrchestrator(
            SagaRepository sagaRepository,
            PaymentClient paymentClient,
            SchedulingClient schedulingClient,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            Money placeholderAmount,
            String placeholderMethod) {
        this.sagaRepository = sagaRepository;
        this.paymentClient = paymentClient;
        this.schedulingClient = schedulingClient;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
        this.placeholderAmount = placeholderAmount;
        this.placeholderMethod = placeholderMethod;
    }

    /**
     * Reacts to {@code appointment.booked}. Defensively no-ops if a saga already exists for this
     * appointment — {@code AbstractIdempotentConsumer} already dedupes by {@code eventId}, but this
     * is the second line of defence against a retried step calling {@code createPayment} twice
     * (README section 10.6's "resumes the last incomplete, idempotent step"); the real idempotency
     * guarantee is {@link PaymentClient#createPayment}'s underlying {@code Idempotency-Key}, keyed
     * deterministically by {@code appointmentId} in the adapter, so even a duplicate call here is safe.
     */
    @Transactional
    public void start(EventEnvelope<AppointmentBookedV1> event) {
        AppointmentBookedV1 payload = event.payload();
        if (sagaRepository.findByAppointmentId(payload.appointmentId()).isPresent()) {
            return;
        }
        UUID paymentId = paymentClient.createPayment(payload.appointmentId(), placeholderAmount, placeholderMethod);
        Instant now = clockProvider.now();
        sagaRepository.save(BookingSaga.create(idGenerator.newId(), payload.appointmentId(), paymentId, placeholderAmount, now));
    }

    /**
     * Reacts to {@code payment.succeeded}. Acts directly on the event's own payload
     * ({@code bookingReferenceId}/{@code paymentId}) rather than first reading back the saga row —
     * so this still does the right thing even if, say, the saga row from {@link #start} hasn't
     * landed yet because of a race between a fast provider capture and a slow local commit.
     */
    @Transactional
    public void onPaymentSucceeded(EventEnvelope<PaymentSucceededV1> event) {
        PaymentSucceededV1 payload = event.payload();
        try {
            schedulingClient.confirm(payload.bookingReferenceId(), payload.paymentId());
            updateSagaStatus(payload.bookingReferenceId(), true, null);
        } catch (ConfirmRejectedException e) {
            onConfirmRejected(payload.bookingReferenceId(), payload.paymentId(), event.region());
        }
    }

    /**
     * Reacts to {@code payment.failed} (README section 9: "release the held slot, notify the
     * user"). No refund here — unlike {@link #onConfirmRejected}, nothing was ever captured, so
     * there's nothing to give back; {@code releaseForPaymentFailure} releases the hold immediately
     * rather than waiting out {@code HoldExpiryJob}'s hold-TTL window.
     */
    @Transactional
    public void onPaymentFailed(EventEnvelope<PaymentFailedV1> event) {
        PaymentFailedV1 payload = event.payload();
        schedulingClient.releaseForPaymentFailure(payload.bookingReferenceId(), PAYMENT_FAILED_REASON);
        updateSagaStatus(payload.bookingReferenceId(), false, PAYMENT_FAILED_REASON);
        publishBookingFailed(payload.bookingReferenceId(), payload.paymentId(), PAYMENT_FAILED_REASON, event.region());
    }

    private void onConfirmRejected(UUID appointmentId, UUID paymentId, Region region) {
        paymentClient.refundFull(paymentId, LATE_PAYMENT_REASON + ":" + appointmentId);
        updateSagaStatus(appointmentId, false, LATE_PAYMENT_REASON);
        publishBookingFailed(appointmentId, paymentId, LATE_PAYMENT_REASON, region);
    }

    private void updateSagaStatus(UUID appointmentId, boolean confirmed, String failureReason) {
        sagaRepository.findByAppointmentId(appointmentId).ifPresent(saga -> {
            Instant now = clockProvider.now();
            sagaRepository.save(confirmed ? saga.confirm(now) : saga.fail(failureReason, now));
        });
    }

    private void publishBookingFailed(UUID appointmentId, UUID paymentId, String reason, Region region) {
        Instant now = clockProvider.now();
        eventPublisher.publish(EventEnvelope.<BookingFailedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("failed")
                .aggregateType("booking")
                .aggregateId(appointmentId.toString())
                .region(region)
                .occurredAt(now)
                .producer("booking-saga")
                .payload(new BookingFailedV1(appointmentId, paymentId, reason, now))
                .build());
    }
}
