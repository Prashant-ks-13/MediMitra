package com.medimitra.scheduling.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.core.exception.SlotUnavailableException;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PaymentVerificationClient;
import com.medimitra.scheduling.application.port.AppointmentRepository;
import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.Appointment;
import com.medimitra.scheduling.domain.Slot;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Plain unit test of the business logic only — {@code @RequiresConsent} is Spring AOP and never
 * fires on a directly-{@code new}-ed instance; see {@code BookingServiceConsentEnforcementTest}
 * for proof the annotation is actually wired and enforced.
 */
class BookingServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private BookingService service(SlotRepository slotRepository, AppointmentRepository appointmentRepository, EventPublisher eventPublisher) {
        return service(slotRepository, appointmentRepository, eventPublisher, mock(PaymentVerificationClient.class));
    }

    private BookingService service(
            SlotRepository slotRepository,
            AppointmentRepository appointmentRepository,
            EventPublisher eventPublisher,
            PaymentVerificationClient paymentVerificationClient) {
        return new BookingService(
                slotRepository, appointmentRepository, eventPublisher, clockProvider, new RandomIdGenerator(), Duration.ofMinutes(10),
                paymentVerificationClient);
    }

    @Test
    void holdClaimsTheSlotAndSavesAPendingPaymentAppointment() {
        UUID doctorId = UUID.randomUUID();
        UUID slotId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        Slot slot = Slot.open(slotId, doctorId, NOW, NOW.plusSeconds(1800));
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.tryHold(eq(slotId), any(), any(), eq(NOW))).thenReturn(true);
        when(slotRepository.findById(slotId)).thenReturn(Optional.of(slot));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        BookingService service = service(slotRepository, appointmentRepository, eventPublisher);

        Appointment appointment = service.hold(patientId, patientId, slotId, Region.IN, "VIDEO", "UPI");

        assertEquals(patientId, appointment.patientId());
        assertEquals(slotId, appointment.slotId());
        assertEquals("UPI", appointment.preferredMethod());
        verify(appointmentRepository).save(appointment);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void holdRejectsWhenTheSlotCannotBeClaimed() {
        UUID slotId = UUID.randomUUID();
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.tryHold(eq(slotId), any(), any(), any())).thenReturn(false);
        BookingService service = service(slotRepository, mock(AppointmentRepository.class), mock(EventPublisher.class));

        assertThrows(
                SlotUnavailableException.class,
                () -> service.hold(UUID.randomUUID(), UUID.randomUUID(), slotId, Region.IN, "VIDEO", null));
    }

    @Test
    void cancelReleasesTheSlotAndMarksTheAppointmentCancelled() {
        UUID appointmentId = UUID.randomUUID();
        UUID bookedBy = UUID.randomUUID();
        Appointment appointment = Appointment.hold(
                appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), bookedBy, "VIDEO", null, Region.IN, NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        SlotRepository slotRepository = mock(SlotRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        BookingService service = service(slotRepository, appointmentRepository, eventPublisher);

        Appointment cancelled = service.cancel(appointmentId, bookedBy, Region.IN, "changed my mind");

        assertEquals(com.medimitra.scheduling.domain.AppointmentStatus.CANCELLED, cancelled.status());
        verify(slotRepository).release(appointment.slotId(), appointment.holdId());
        verify(appointmentRepository).save(cancelled);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void cancelRejectsWhenTheCallerDidNotBookTheAppointment() {
        UUID appointmentId = UUID.randomUUID();
        Appointment appointment = Appointment.hold(
                appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        BookingService service = service(mock(SlotRepository.class), appointmentRepository, mock(EventPublisher.class));

        assertThrows(
                ConsentRequiredException.class,
                () -> service.cancel(appointmentId, UUID.randomUUID(), Region.IN, "not mine"));
    }

    @Test
    void cancelRejectsWhenTheAppointmentIsAlreadyCancelled() {
        UUID appointmentId = UUID.randomUUID();
        UUID bookedBy = UUID.randomUUID();
        Appointment cancelled = Appointment
                .hold(appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), bookedBy, "VIDEO", null, Region.IN, NOW.minusSeconds(120))
                .cancel("already gone", NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(cancelled));
        BookingService service = service(mock(SlotRepository.class), appointmentRepository, mock(EventPublisher.class));

        assertThrows(
                InvalidStateTransitionException.class,
                () -> service.cancel(appointmentId, bookedBy, Region.IN, "again"));
    }

    @Test
    void cancelRejectsWhenNoSuchAppointmentExists() {
        UUID appointmentId = UUID.randomUUID();
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());
        BookingService service = service(mock(SlotRepository.class), appointmentRepository, mock(EventPublisher.class));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.cancel(appointmentId, UUID.randomUUID(), Region.IN, null));
    }

    @Test
    void cancelRejectsWhenTheHoldAlreadyExpired() {
        UUID appointmentId = UUID.randomUUID();
        UUID bookedBy = UUID.randomUUID();
        Appointment expired = Appointment
                .hold(appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), bookedBy, "VIDEO", null, Region.IN, NOW.minusSeconds(120))
                .expire(NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(expired));
        BookingService service = service(mock(SlotRepository.class), appointmentRepository, mock(EventPublisher.class));

        assertThrows(
                InvalidStateTransitionException.class,
                () -> service.cancel(appointmentId, bookedBy, Region.IN, "too late"));
    }

    @Test
    void expireHoldReleasesTheSlotAndMarksTheAppointmentExpired() {
        UUID appointmentId = UUID.randomUUID();
        Appointment appointment = Appointment.hold(
                appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        SlotRepository slotRepository = mock(SlotRepository.class);
        BookingService service = service(slotRepository, appointmentRepository, mock(EventPublisher.class));

        service.expireHold(appointmentId);

        verify(slotRepository).release(appointment.slotId(), appointment.holdId());
        verify(appointmentRepository)
                .save(org.mockito.ArgumentMatchers.argThat(saved -> saved.isExpired() && saved.id().equals(appointmentId)));
    }

    @Test
    void expireHoldIsANoOpWhenTheAppointmentIsNoLongerPendingPayment() {
        UUID appointmentId = UUID.randomUUID();
        Appointment cancelled = Appointment
                .hold(appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                        NOW.minusSeconds(120))
                .cancel("patient request", NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(cancelled));
        SlotRepository slotRepository = mock(SlotRepository.class);
        BookingService service = service(slotRepository, appointmentRepository, mock(EventPublisher.class));

        service.expireHold(appointmentId);

        verify(slotRepository, org.mockito.Mockito.never()).release(any(), any());
        verify(appointmentRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void expireHoldIsANoOpWhenNoSuchAppointmentExists() {
        UUID appointmentId = UUID.randomUUID();
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());
        SlotRepository slotRepository = mock(SlotRepository.class);
        BookingService service = service(slotRepository, appointmentRepository, mock(EventPublisher.class));

        service.expireHold(appointmentId);

        verify(slotRepository, org.mockito.Mockito.never()).release(any(), any());
    }

    @Test
    void confirmVerifiesPaymentBooksTheSlotAndMarksTheAppointmentConfirmed() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Appointment appointment = Appointment.hold(
                appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.markBooked(appointment.slotId(), appointment.holdId())).thenReturn(true);
        PaymentVerificationClient paymentVerificationClient = mock(PaymentVerificationClient.class);
        when(paymentVerificationClient.isCaptured(paymentId, appointmentId)).thenReturn(true);
        BookingService service = service(slotRepository, appointmentRepository, mock(EventPublisher.class), paymentVerificationClient);

        Appointment confirmed = service.confirm(appointmentId, paymentId);

        assertEquals(com.medimitra.scheduling.domain.AppointmentStatus.CONFIRMED, confirmed.status());
        verify(slotRepository).markBooked(appointment.slotId(), appointment.holdId());
        verify(appointmentRepository).save(confirmed);
    }

    @Test
    void confirmRejectsWhenPaymentIsNotVerified() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Appointment appointment = Appointment.hold(
                appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        SlotRepository slotRepository = mock(SlotRepository.class);
        PaymentVerificationClient paymentVerificationClient = mock(PaymentVerificationClient.class);
        when(paymentVerificationClient.isCaptured(paymentId, appointmentId)).thenReturn(false);
        BookingService service = service(slotRepository, appointmentRepository, mock(EventPublisher.class), paymentVerificationClient);

        assertThrows(ConflictException.class, () -> service.confirm(appointmentId, paymentId));
        verify(slotRepository, org.mockito.Mockito.never()).markBooked(any(), any());
    }

    @Test
    void confirmRejectsWhenTheAppointmentIsNotPendingPayment() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Appointment cancelled = Appointment
                .hold(appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                        NOW.minusSeconds(120))
                .cancel("changed my mind", NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(cancelled));
        PaymentVerificationClient paymentVerificationClient = mock(PaymentVerificationClient.class);
        BookingService service = service(mock(SlotRepository.class), appointmentRepository, mock(EventPublisher.class), paymentVerificationClient);

        assertThrows(InvalidStateTransitionException.class, () -> service.confirm(appointmentId, paymentId));
        verify(paymentVerificationClient, org.mockito.Mockito.never()).isCaptured(any(), any());
    }

    @Test
    void confirmRejectsWhenTheHoldExpiredWhilePaymentWasBeingVerified() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Appointment appointment = Appointment.hold(
                appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.markBooked(appointment.slotId(), appointment.holdId())).thenReturn(false);
        PaymentVerificationClient paymentVerificationClient = mock(PaymentVerificationClient.class);
        when(paymentVerificationClient.isCaptured(paymentId, appointmentId)).thenReturn(true);
        BookingService service = service(slotRepository, appointmentRepository, mock(EventPublisher.class), paymentVerificationClient);

        assertThrows(SlotUnavailableException.class, () -> service.confirm(appointmentId, paymentId));
        verify(appointmentRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void releaseForFailedPaymentReleasesTheSlotAndCancelsTheAppointment() {
        UUID appointmentId = UUID.randomUUID();
        Appointment appointment = Appointment.hold(
                appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        SlotRepository slotRepository = mock(SlotRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        BookingService service = service(slotRepository, appointmentRepository, eventPublisher);

        Appointment released = service.releaseForFailedPayment(appointmentId, "PAYMENT_FAILED");

        assertEquals(com.medimitra.scheduling.domain.AppointmentStatus.CANCELLED, released.status());
        verify(slotRepository).release(appointment.slotId(), appointment.holdId());
        verify(appointmentRepository).save(released);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void releaseForFailedPaymentIsANoOpWhenTheAppointmentIsNoLongerPendingPayment() {
        UUID appointmentId = UUID.randomUUID();
        Appointment confirmed = Appointment
                .hold(appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN,
                        NOW.minusSeconds(120))
                .confirm(NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(confirmed));
        SlotRepository slotRepository = mock(SlotRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        BookingService service = service(slotRepository, appointmentRepository, eventPublisher);

        Appointment result = service.releaseForFailedPayment(appointmentId, "PAYMENT_FAILED");

        assertEquals(com.medimitra.scheduling.domain.AppointmentStatus.CONFIRMED, result.status());
        verify(slotRepository, org.mockito.Mockito.never()).release(any(), any());
        verify(appointmentRepository, org.mockito.Mockito.never()).save(any());
        verify(eventPublisher, org.mockito.Mockito.never()).publish(any());
    }

    @Test
    void releaseForFailedPaymentRejectsWhenNoSuchAppointmentExists() {
        UUID appointmentId = UUID.randomUUID();
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());
        BookingService service = service(mock(SlotRepository.class), appointmentRepository, mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.releaseForFailedPayment(appointmentId, "PAYMENT_FAILED"));
    }

    @Test
    void getAppointmentReturnsTheAppointment() {
        UUID appointmentId = UUID.randomUUID();
        Appointment appointment = Appointment.hold(
                appointmentId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "VIDEO", "CARD", Region.IN,
                NOW.minusSeconds(60));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        BookingService service = service(mock(SlotRepository.class), appointmentRepository, mock(EventPublisher.class));

        Appointment found = service.getAppointment(appointmentId);

        assertEquals(appointment, found);
        assertEquals("CARD", found.preferredMethod());
    }

    @Test
    void getAppointmentRejectsWhenNoSuchAppointmentExists() {
        UUID appointmentId = UUID.randomUUID();
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());
        BookingService service = service(mock(SlotRepository.class), appointmentRepository, mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.getAppointment(appointmentId));
    }
}
