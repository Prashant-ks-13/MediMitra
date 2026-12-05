package com.medimitra.bookingsaga.application;

import com.medimitra.bookingsaga.application.port.ConfirmRejectedException;
import com.medimitra.bookingsaga.application.port.LabOrderBookingDetails;
import com.medimitra.bookingsaga.application.port.LabOrderClient;
import com.medimitra.bookingsaga.application.port.PaymentClient;
import com.medimitra.bookingsaga.application.port.PaymentOutcome;
import com.medimitra.bookingsaga.application.port.ProviderDirectoryClient;
import com.medimitra.bookingsaga.application.port.SagaRepository;
import com.medimitra.bookingsaga.application.port.SchedulingClient;
import com.medimitra.bookingsaga.domain.BookingSaga;
import com.medimitra.bookingsaga.domain.BookingType;
import com.medimitra.common.contracts.event.AppointmentBookedV1;
import com.medimitra.common.contracts.event.BookingFailedV2;
import com.medimitra.common.contracts.event.LabOrderBookedV1;
import com.medimitra.common.contracts.event.PaymentFailedV1;
import com.medimitra.common.contracts.event.PaymentSucceededV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Money;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import java.time.Instant;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * README section 3.3/10.5's {@code BookingSagaOrchestrator} — coordinates Scheduling/Lab Order and
 * Payment, none of which know the others exist: the happy path (create payment, confirm on
 * success), the "late payment" compensation branch (hold expired before the confirm call could
 * land), {@code payment.failed} (README section 9), and {@link #resume}, used by
 * {@code SagaRecoveryJob} to proactively resume a saga stuck without ever receiving a
 * {@code payment.succeeded}/{@code payment.failed} event (README section 10.6).
 *
 * <p>{@code onPaymentSucceeded}/{@code onPaymentFailed} always look the persisted {@link BookingSaga}
 * row up first now, rather than acting on the event payload directly — {@code bookingType} (needed
 * to pick {@link SchedulingClient} vs {@link LabOrderClient}) only exists on that row, never on the
 * event itself. This trades away the previous resilience against the saga row not having committed
 * yet; that rare race is still covered, just by {@code SagaRecoveryJob} instead — a saga stuck in
 * {@code PAYMENT_CREATED} past its threshold gets resumed via {@link #resume}, which always has the
 * row already and polls Payment's own current status rather than relying on the lost event.
 */
public class BookingSagaOrchestrator {

    private static final String LATE_PAYMENT_REASON = "LATE_PAYMENT";
    private static final String PAYMENT_FAILED_REASON = "PAYMENT_FAILED";

    private final SagaRepository sagaRepository;
    private final PaymentClient paymentClient;
    private final SchedulingClient schedulingClient;
    private final LabOrderClient labOrderClient;
    private final ProviderDirectoryClient providerDirectoryClient;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;
    private final Money placeholderAmount;
    private final String placeholderMethod;

    public BookingSagaOrchestrator(
            SagaRepository sagaRepository,
            PaymentClient paymentClient,
            SchedulingClient schedulingClient,
            LabOrderClient labOrderClient,
            ProviderDirectoryClient providerDirectoryClient,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            Money placeholderAmount,
            String placeholderMethod) {
        this.sagaRepository = sagaRepository;
        this.paymentClient = paymentClient;
        this.schedulingClient = schedulingClient;
        this.labOrderClient = labOrderClient;
        this.providerDirectoryClient = providerDirectoryClient;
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
     * The amount charged is the doctor's own {@code consultationFee} from Provider Directory when
     * they've set one, falling back to the placeholder otherwise; the method is the patient's own
     * {@code preferredMethod} from Scheduling when they expressed one at booking time, falling
     * back to the placeholder otherwise too.
     */
    @Transactional
    public void start(EventEnvelope<AppointmentBookedV1> event) {
        AppointmentBookedV1 payload = event.payload();
        if (sagaRepository.findByBookingReferenceId(payload.appointmentId()).isPresent()) {
            return;
        }
        Money amount = providerDirectoryClient.findConsultationFee(payload.doctorId()).orElse(placeholderAmount);
        String method = schedulingClient.findPreferredMethod(payload.appointmentId()).orElse(placeholderMethod);
        UUID paymentId = paymentClient.createPayment(BookingType.APPOINTMENT, payload.appointmentId(), amount, method);
        Instant now = clockProvider.now();
        sagaRepository.save(
                BookingSaga.create(idGenerator.newId(), BookingType.APPOINTMENT, payload.appointmentId(), paymentId, amount, event.region(), now));
    }

    /**
     * Reacts to {@code lab_order.booked} — same shape as {@link #start}, except the price is Lab
     * Order's own already-resolved {@code priceSnapshot} (read back via {@link LabOrderClient}),
     * not something a separate pricing service provides.
     */
    @Transactional
    public void startLabOrder(EventEnvelope<LabOrderBookedV1> event) {
        LabOrderBookedV1 payload = event.payload();
        if (sagaRepository.findByBookingReferenceId(payload.labOrderId()).isPresent()) {
            return;
        }
        LabOrderBookingDetails details =
                labOrderClient.findBookingDetails(payload.labOrderId()).orElse(new LabOrderBookingDetails(placeholderAmount, placeholderMethod));
        UUID paymentId = paymentClient.createPayment(BookingType.LAB_ORDER, payload.labOrderId(), details.priceSnapshot(), details.preferredMethod());
        Instant now = clockProvider.now();
        sagaRepository.save(BookingSaga.create(
                idGenerator.newId(), BookingType.LAB_ORDER, payload.labOrderId(), paymentId, details.priceSnapshot(), event.region(), now));
    }

    /**
     * Reacts to {@code payment.succeeded}. A no-op if the saga row hasn't landed yet — see this
     * class's Javadoc for why {@code onPaymentSucceeded}/{@code onPaymentFailed} need the row
     * before they can dispatch at all now, and how {@code SagaRecoveryJob} still covers that race.
     */
    @Transactional
    public void onPaymentSucceeded(EventEnvelope<PaymentSucceededV1> event) {
        PaymentSucceededV1 payload = event.payload();
        sagaRepository.findByBookingReferenceId(payload.bookingReferenceId()).ifPresent(saga -> confirmOrCompensate(saga, payload.paymentId()));
    }

    /**
     * Reacts to {@code payment.failed} (README section 9: "release the held slot, notify the
     * user"). No refund here — unlike the late-payment branch, nothing was ever captured, so
     * there's nothing to give back; releasing happens immediately rather than waiting out
     * {@code HoldExpiryJob}'s hold-TTL window.
     */
    @Transactional
    public void onPaymentFailed(EventEnvelope<PaymentFailedV1> event) {
        PaymentFailedV1 payload = event.payload();
        sagaRepository.findByBookingReferenceId(payload.bookingReferenceId()).ifPresent(saga -> releaseAndFail(saga, payload.paymentId()));
    }

    /**
     * Called by {@code SagaRecoveryJob} for a saga that has sat in {@code PAYMENT_CREATED} past
     * its stuck-threshold with no {@code payment.succeeded}/{@code payment.failed} ever arriving —
     * proactively polls Payment's own status rather than waiting any longer for an event that may
     * have been lost. {@code PENDING} is a no-op: still genuinely in flight, try again next run.
     */
    @Transactional
    public void resume(BookingSaga saga) {
        PaymentOutcome outcome = paymentClient.fetchStatus(saga.paymentId());
        if (outcome == PaymentOutcome.CAPTURED) {
            confirmOrCompensate(saga, saga.paymentId());
        } else if (outcome == PaymentOutcome.FAILED) {
            releaseAndFail(saga, saga.paymentId());
        }
    }

    private void confirmOrCompensate(BookingSaga saga, UUID paymentId) {
        try {
            confirm(saga, paymentId);
            updateSagaStatus(saga, true, null);
        } catch (ConfirmRejectedException e) {
            paymentClient.refundFull(paymentId, LATE_PAYMENT_REASON + ":" + saga.bookingReferenceId());
            updateSagaStatus(saga, false, LATE_PAYMENT_REASON);
            publishBookingFailed(saga, paymentId, LATE_PAYMENT_REASON);
        }
    }

    private void confirm(BookingSaga saga, UUID paymentId) {
        switch (saga.bookingType()) {
            case APPOINTMENT -> schedulingClient.confirm(saga.bookingReferenceId(), paymentId);
            case LAB_ORDER -> labOrderClient.confirm(saga.bookingReferenceId(), paymentId);
        }
    }

    private void releaseAndFail(BookingSaga saga, UUID paymentId) {
        switch (saga.bookingType()) {
            case APPOINTMENT -> schedulingClient.releaseForPaymentFailure(saga.bookingReferenceId(), PAYMENT_FAILED_REASON);
            case LAB_ORDER -> labOrderClient.releaseForPaymentFailure(saga.bookingReferenceId(), PAYMENT_FAILED_REASON);
        }
        updateSagaStatus(saga, false, PAYMENT_FAILED_REASON);
        publishBookingFailed(saga, paymentId, PAYMENT_FAILED_REASON);
    }

    private void updateSagaStatus(BookingSaga saga, boolean confirmed, String failureReason) {
        Instant now = clockProvider.now();
        sagaRepository.save(confirmed ? saga.confirm(now) : saga.fail(failureReason, now));
    }

    private void publishBookingFailed(BookingSaga saga, UUID paymentId, String reason) {
        Instant now = clockProvider.now();
        com.medimitra.common.contracts.event.BookingType eventBookingType = switch (saga.bookingType()) {
            case APPOINTMENT -> com.medimitra.common.contracts.event.BookingType.APPOINTMENT;
            case LAB_ORDER -> com.medimitra.common.contracts.event.BookingType.LAB_ORDER;
        };
        eventPublisher.publish(EventEnvelope.<BookingFailedV2>builder()
                .eventId(idGenerator.newId())
                .eventType("failed")
                .aggregateType("booking")
                .aggregateId(saga.bookingReferenceId().toString())
                .region(saga.region())
                .occurredAt(now)
                .producer("booking-saga")
                .schemaVersion(2)
                .payload(new BookingFailedV2(saga.bookingReferenceId(), paymentId, eventBookingType, reason, now))
                .build());
    }
}
