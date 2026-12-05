package com.medimitra.bookingsaga.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.medimitra.bookingsaga.domain.SagaStatus;
import com.medimitra.common.contracts.event.AppointmentBookedV1;
import com.medimitra.common.contracts.event.BookingFailedV2;
import com.medimitra.common.contracts.event.LabOrderBookedV1;
import com.medimitra.common.contracts.event.PaymentFailedV1;
import com.medimitra.common.contracts.event.PaymentSucceededV1;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookingSagaOrchestratorTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");
    private static final Money PLACEHOLDER_AMOUNT = new Money(50_000, "INR");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private BookingSagaOrchestrator orchestrator(
            SagaRepository sagaRepository, PaymentClient paymentClient, SchedulingClient schedulingClient, EventPublisher eventPublisher) {
        return orchestrator(sagaRepository, paymentClient, schedulingClient, mock(LabOrderClient.class), eventPublisher);
    }

    private BookingSagaOrchestrator orchestrator(
            SagaRepository sagaRepository,
            PaymentClient paymentClient,
            SchedulingClient schedulingClient,
            LabOrderClient labOrderClient,
            EventPublisher eventPublisher) {
        ProviderDirectoryClient providerDirectoryClient = mock(ProviderDirectoryClient.class);
        when(providerDirectoryClient.findConsultationFee(any())).thenReturn(Optional.empty());
        return orchestrator(sagaRepository, paymentClient, schedulingClient, labOrderClient, providerDirectoryClient, eventPublisher);
    }

    private BookingSagaOrchestrator orchestrator(
            SagaRepository sagaRepository,
            PaymentClient paymentClient,
            SchedulingClient schedulingClient,
            LabOrderClient labOrderClient,
            ProviderDirectoryClient providerDirectoryClient,
            EventPublisher eventPublisher) {
        return new BookingSagaOrchestrator(
                sagaRepository, paymentClient, schedulingClient, labOrderClient, providerDirectoryClient, eventPublisher, clockProvider,
                new RandomIdGenerator(), PLACEHOLDER_AMOUNT, "UPI");
    }

    private EventEnvelope<AppointmentBookedV1> bookedEvent(UUID appointmentId) {
        return EventEnvelope.<AppointmentBookedV1>builder()
                .eventId(UUID.randomUUID())
                .eventType("booked")
                .aggregateType("appointment")
                .aggregateId(appointmentId.toString())
                .region(Region.IN)
                .occurredAt(NOW)
                .producer("scheduling")
                .payload(new AppointmentBookedV1(
                        appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO",
                        NOW.plusSeconds(600), NOW))
                .build();
    }

    private EventEnvelope<LabOrderBookedV1> labOrderBookedEvent(UUID labOrderId) {
        return EventEnvelope.<LabOrderBookedV1>builder()
                .eventId(UUID.randomUUID())
                .eventType("booked")
                .aggregateType("lab_order")
                .aggregateId(labOrderId.toString())
                .region(Region.IN)
                .occurredAt(NOW)
                .producer("lab-order")
                .payload(new LabOrderBookedV1(labOrderId, UUID.randomUUID(), UUID.randomUUID(), "HOME", NOW.plusSeconds(3600), NOW))
                .build();
    }

    private EventEnvelope<PaymentSucceededV1> succeededEvent(UUID bookingReferenceId, UUID paymentId) {
        return EventEnvelope.<PaymentSucceededV1>builder()
                .eventId(UUID.randomUUID())
                .eventType("succeeded")
                .aggregateType("payment")
                .aggregateId(paymentId.toString())
                .region(Region.IN)
                .occurredAt(NOW)
                .producer("payment")
                .payload(new PaymentSucceededV1(paymentId, bookingReferenceId, PLACEHOLDER_AMOUNT, "RAZORPAY", NOW))
                .build();
    }

    private EventEnvelope<PaymentFailedV1> failedEvent(UUID bookingReferenceId, UUID paymentId) {
        return EventEnvelope.<PaymentFailedV1>builder()
                .eventId(UUID.randomUUID())
                .eventType("failed")
                .aggregateType("payment")
                .aggregateId(paymentId.toString())
                .region(Region.IN)
                .occurredAt(NOW)
                .producer("payment")
                .payload(new PaymentFailedV1(paymentId, bookingReferenceId, PLACEHOLDER_AMOUNT, "RAZORPAY", "card declined", NOW))
                .build();
    }

    @Test
    void startCreatesAPaymentAndPersistsTheSaga() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.empty());
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.createPayment(eq(BookingType.APPOINTMENT), eq(appointmentId), eq(PLACEHOLDER_AMOUNT), eq("UPI"))).thenReturn(paymentId);
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, mock(SchedulingClient.class), mock(EventPublisher.class));

        orchestrator.start(bookedEvent(appointmentId));

        verify(sagaRepository).save(argThat(saga -> saga.bookingType() == BookingType.APPOINTMENT
                && saga.bookingReferenceId().equals(appointmentId)
                && saga.paymentId().equals(paymentId)
                && saga.status() == SagaStatus.PAYMENT_CREATED));
    }

    @Test
    void startUsesTheDoctorsRealConsultationFeeWhenProviderDirectoryHasOne() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Money realFee = new Money(75_000, "INR");
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.empty());
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.createPayment(eq(BookingType.APPOINTMENT), eq(appointmentId), eq(realFee), eq("UPI"))).thenReturn(paymentId);
        ProviderDirectoryClient providerDirectoryClient = mock(ProviderDirectoryClient.class);
        when(providerDirectoryClient.findConsultationFee(any())).thenReturn(Optional.of(realFee));
        BookingSagaOrchestrator orchestrator = orchestrator(
                sagaRepository, paymentClient, mock(SchedulingClient.class), mock(LabOrderClient.class), providerDirectoryClient,
                mock(EventPublisher.class));

        orchestrator.start(bookedEvent(appointmentId));

        verify(paymentClient).createPayment(BookingType.APPOINTMENT, appointmentId, realFee, "UPI");
        verify(sagaRepository).save(argThat(saga -> saga.amount().equals(realFee)));
    }

    @Test
    void startFallsBackToThePlaceholderWhenProviderDirectoryHasNoFee() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.empty());
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.createPayment(eq(BookingType.APPOINTMENT), eq(appointmentId), eq(PLACEHOLDER_AMOUNT), eq("UPI"))).thenReturn(paymentId);
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, mock(SchedulingClient.class), mock(EventPublisher.class));

        orchestrator.start(bookedEvent(appointmentId));

        verify(paymentClient).createPayment(BookingType.APPOINTMENT, appointmentId, PLACEHOLDER_AMOUNT, "UPI");
    }

    @Test
    void startUsesThePatientsRealPreferredMethodWhenSchedulingHasOne() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.empty());
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.createPayment(eq(BookingType.APPOINTMENT), eq(appointmentId), eq(PLACEHOLDER_AMOUNT), eq("CARD"))).thenReturn(paymentId);
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        when(schedulingClient.findPreferredMethod(appointmentId)).thenReturn(Optional.of("CARD"));
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, schedulingClient, mock(EventPublisher.class));

        orchestrator.start(bookedEvent(appointmentId));

        verify(paymentClient).createPayment(BookingType.APPOINTMENT, appointmentId, PLACEHOLDER_AMOUNT, "CARD");
    }

    @Test
    void startFallsBackToThePlaceholderMethodWhenSchedulingHasNoPreference() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.empty());
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.createPayment(eq(BookingType.APPOINTMENT), eq(appointmentId), eq(PLACEHOLDER_AMOUNT), eq("UPI"))).thenReturn(paymentId);
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        when(schedulingClient.findPreferredMethod(appointmentId)).thenReturn(Optional.empty());
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, schedulingClient, mock(EventPublisher.class));

        orchestrator.start(bookedEvent(appointmentId));

        verify(paymentClient).createPayment(BookingType.APPOINTMENT, appointmentId, PLACEHOLDER_AMOUNT, "UPI");
    }

    @Test
    void startIsANoOpWhenASagaAlreadyExistsForThisAppointment() {
        UUID appointmentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(appointmentId))
                .thenReturn(Optional.of(BookingSaga.create(
                        UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, UUID.randomUUID(), PLACEHOLDER_AMOUNT, Region.IN, NOW)));
        PaymentClient paymentClient = mock(PaymentClient.class);
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, mock(SchedulingClient.class), mock(EventPublisher.class));

        orchestrator.start(bookedEvent(appointmentId));

        verify(paymentClient, never()).createPayment(any(), any(), any(), any());
        verify(sagaRepository, never()).save(any());
    }

    @Test
    void startLabOrderCreatesAPaymentUsingTheLabOrdersOwnPriceSnapshot() {
        UUID labOrderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Money realPrice = new Money(8_000, "INR");
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(labOrderId)).thenReturn(Optional.empty());
        LabOrderClient labOrderClient = mock(LabOrderClient.class);
        when(labOrderClient.findBookingDetails(labOrderId)).thenReturn(Optional.of(new LabOrderBookingDetails(realPrice, "UPI")));
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.createPayment(eq(BookingType.LAB_ORDER), eq(labOrderId), eq(realPrice), eq("UPI"))).thenReturn(paymentId);
        BookingSagaOrchestrator orchestrator =
                orchestrator(sagaRepository, paymentClient, mock(SchedulingClient.class), labOrderClient, mock(EventPublisher.class));

        orchestrator.startLabOrder(labOrderBookedEvent(labOrderId));

        verify(sagaRepository).save(argThat(saga -> saga.bookingType() == BookingType.LAB_ORDER
                && saga.bookingReferenceId().equals(labOrderId)
                && saga.paymentId().equals(paymentId)
                && saga.amount().equals(realPrice)));
    }

    @Test
    void startLabOrderFallsBackToThePlaceholderWhenLabOrderIsNotFound() {
        UUID labOrderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(labOrderId)).thenReturn(Optional.empty());
        LabOrderClient labOrderClient = mock(LabOrderClient.class);
        when(labOrderClient.findBookingDetails(labOrderId)).thenReturn(Optional.empty());
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.createPayment(eq(BookingType.LAB_ORDER), eq(labOrderId), eq(PLACEHOLDER_AMOUNT), eq("UPI"))).thenReturn(paymentId);
        BookingSagaOrchestrator orchestrator =
                orchestrator(sagaRepository, paymentClient, mock(SchedulingClient.class), labOrderClient, mock(EventPublisher.class));

        orchestrator.startLabOrder(labOrderBookedEvent(labOrderId));

        verify(paymentClient).createPayment(BookingType.LAB_ORDER, labOrderId, PLACEHOLDER_AMOUNT, "UPI");
    }

    @Test
    void startLabOrderIsANoOpWhenASagaAlreadyExistsForThisLabOrder() {
        UUID labOrderId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(labOrderId))
                .thenReturn(Optional.of(BookingSaga.create(
                        UUID.randomUUID(), BookingType.LAB_ORDER, labOrderId, UUID.randomUUID(), PLACEHOLDER_AMOUNT, Region.IN, NOW)));
        PaymentClient paymentClient = mock(PaymentClient.class);
        BookingSagaOrchestrator orchestrator =
                orchestrator(sagaRepository, paymentClient, mock(SchedulingClient.class), mock(LabOrderClient.class), mock(EventPublisher.class));

        orchestrator.startLabOrder(labOrderBookedEvent(labOrderId));

        verify(paymentClient, never()).createPayment(any(), any(), any(), any());
        verify(sagaRepository, never()).save(any());
    }

    @Test
    void onPaymentSucceededConfirmsTheAppointmentAndMarksTheSagaConfirmed() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.of(saga));
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        BookingSagaOrchestrator orchestrator =
                orchestrator(sagaRepository, mock(PaymentClient.class), schedulingClient, mock(EventPublisher.class));

        orchestrator.onPaymentSucceeded(succeededEvent(appointmentId, paymentId));

        verify(schedulingClient).confirm(appointmentId, paymentId);
        verify(sagaRepository).save(argThat(s -> s.status() == SagaStatus.CONFIRMED));
    }

    @Test
    void onPaymentSucceededConfirmsTheLabOrderWhenTheSagaIsForALabOrder() {
        UUID labOrderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        BookingSaga saga = BookingSaga.create(UUID.randomUUID(), BookingType.LAB_ORDER, labOrderId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        when(sagaRepository.findByBookingReferenceId(labOrderId)).thenReturn(Optional.of(saga));
        LabOrderClient labOrderClient = mock(LabOrderClient.class);
        BookingSagaOrchestrator orchestrator =
                orchestrator(sagaRepository, mock(PaymentClient.class), mock(SchedulingClient.class), labOrderClient, mock(EventPublisher.class));

        orchestrator.onPaymentSucceeded(succeededEvent(labOrderId, paymentId));

        verify(labOrderClient).confirm(labOrderId, paymentId);
        verify(sagaRepository).save(argThat(s -> s.status() == SagaStatus.CONFIRMED));
    }

    @Test
    void onPaymentSucceededRefundsAndPublishesBookingFailedWhenConfirmIsRejected() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.of(saga));
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        doThrow(new ConfirmRejectedException(appointmentId, paymentId, null)).when(schedulingClient).confirm(appointmentId, paymentId);
        PaymentClient paymentClient = mock(PaymentClient.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, schedulingClient, eventPublisher);

        orchestrator.onPaymentSucceeded(succeededEvent(appointmentId, paymentId));

        verify(paymentClient).refundFull(paymentId, "LATE_PAYMENT:" + appointmentId);
        verify(sagaRepository).save(argThat(s -> s.status() == SagaStatus.FAILED && "LATE_PAYMENT".equals(s.failureReason())));
        verify(eventPublisher).publish(argThat(envelope -> envelope.payload() instanceof BookingFailedV2 failed
                && failed.bookingReferenceId().equals(appointmentId)
                && failed.paymentId().equals(paymentId)));
    }

    @Test
    void onPaymentSucceededIsANoOpWhenNoSagaRowExistsYet() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.empty());
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        BookingSagaOrchestrator orchestrator =
                orchestrator(sagaRepository, mock(PaymentClient.class), schedulingClient, mock(EventPublisher.class));

        orchestrator.onPaymentSucceeded(succeededEvent(appointmentId, paymentId));

        verify(schedulingClient, never()).confirm(any(), any());
        verify(sagaRepository, never()).save(any());
    }

    @Test
    void onPaymentFailedReleasesTheHoldMarksTheSagaFailedAndPublishesBookingFailed() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        when(sagaRepository.findByBookingReferenceId(appointmentId)).thenReturn(Optional.of(saga));
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        PaymentClient paymentClient = mock(PaymentClient.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, schedulingClient, eventPublisher);

        orchestrator.onPaymentFailed(failedEvent(appointmentId, paymentId));

        verify(schedulingClient).releaseForPaymentFailure(appointmentId, "PAYMENT_FAILED");
        verify(paymentClient, never()).refundFull(any(), any());
        verify(sagaRepository).save(argThat(s -> s.status() == SagaStatus.FAILED && "PAYMENT_FAILED".equals(s.failureReason())));
        verify(eventPublisher).publish(argThat(envelope -> envelope.payload() instanceof BookingFailedV2 failed
                && failed.bookingReferenceId().equals(appointmentId)
                && failed.paymentId().equals(paymentId)
                && "PAYMENT_FAILED".equals(failed.reason())));
    }

    @Test
    void onPaymentFailedReleasesTheLabOrderWhenTheSagaIsForALabOrder() {
        UUID labOrderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        SagaRepository sagaRepository = mock(SagaRepository.class);
        BookingSaga saga = BookingSaga.create(UUID.randomUUID(), BookingType.LAB_ORDER, labOrderId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        when(sagaRepository.findByBookingReferenceId(labOrderId)).thenReturn(Optional.of(saga));
        LabOrderClient labOrderClient = mock(LabOrderClient.class);
        BookingSagaOrchestrator orchestrator =
                orchestrator(sagaRepository, mock(PaymentClient.class), mock(SchedulingClient.class), labOrderClient, mock(EventPublisher.class));

        orchestrator.onPaymentFailed(failedEvent(labOrderId, paymentId));

        verify(labOrderClient).releaseForPaymentFailure(labOrderId, "PAYMENT_FAILED");
        verify(sagaRepository).save(argThat(s -> s.status() == SagaStatus.FAILED));
    }

    @Test
    void resumeConfirmsWhenPaymentClientReportsCaptured() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        SagaRepository sagaRepository = mock(SagaRepository.class);
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.fetchStatus(paymentId)).thenReturn(PaymentOutcome.CAPTURED);
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, schedulingClient, mock(EventPublisher.class));

        orchestrator.resume(saga);

        verify(schedulingClient).confirm(appointmentId, paymentId);
        verify(sagaRepository).save(argThat(s -> s.status() == SagaStatus.CONFIRMED));
    }

    @Test
    void resumeReleasesTheHoldWhenPaymentClientReportsFailed() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        SagaRepository sagaRepository = mock(SagaRepository.class);
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.fetchStatus(paymentId)).thenReturn(PaymentOutcome.FAILED);
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, schedulingClient, mock(EventPublisher.class));

        orchestrator.resume(saga);

        verify(schedulingClient).releaseForPaymentFailure(appointmentId, "PAYMENT_FAILED");
        verify(sagaRepository).save(argThat(s -> s.status() == SagaStatus.FAILED));
    }

    @Test
    void resumeIsANoOpWhenPaymentClientReportsStillPending() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        BookingSaga saga =
                BookingSaga.create(UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        SagaRepository sagaRepository = mock(SagaRepository.class);
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.fetchStatus(paymentId)).thenReturn(PaymentOutcome.PENDING);
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        BookingSagaOrchestrator orchestrator = orchestrator(sagaRepository, paymentClient, schedulingClient, mock(EventPublisher.class));

        orchestrator.resume(saga);

        verify(schedulingClient, never()).confirm(any(), any());
        verify(schedulingClient, never()).releaseForPaymentFailure(any(), any());
        verify(sagaRepository, never()).save(any());
    }

    @Test
    void resumeConfirmsTheLabOrderWhenTheSagaIsForALabOrder() {
        UUID labOrderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        BookingSaga saga = BookingSaga.create(UUID.randomUUID(), BookingType.LAB_ORDER, labOrderId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW);
        SagaRepository sagaRepository = mock(SagaRepository.class);
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.fetchStatus(paymentId)).thenReturn(PaymentOutcome.CAPTURED);
        LabOrderClient labOrderClient = mock(LabOrderClient.class);
        BookingSagaOrchestrator orchestrator =
                orchestrator(sagaRepository, paymentClient, mock(SchedulingClient.class), labOrderClient, mock(EventPublisher.class));

        orchestrator.resume(saga);

        verify(labOrderClient).confirm(labOrderId, paymentId);
        verify(sagaRepository).save(argThat(s -> s.status() == SagaStatus.CONFIRMED));
    }
}
