package com.medimitra.scheduling.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PaymentVerificationClient;
import com.medimitra.scheduling.application.port.AppointmentRepository;
import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.Appointment;
import com.medimitra.scheduling.domain.Slot;
import com.medimitra.scheduling.domain.SlotStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** {@link BookingService} isn't mocked here — Mockito's inline mock maker can't instrument it on this JVM; a real instance wired with mocked ports is used instead. */
class HoldExpiryJobTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:10:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private BookingService bookingService(SlotRepository slotRepository, AppointmentRepository appointmentRepository) {
        return new BookingService(
                slotRepository, appointmentRepository, mock(EventPublisher.class), clockProvider, new RandomIdGenerator(),
                Duration.ofMinutes(10), mock(PaymentVerificationClient.class));
    }

    private Slot heldSlot(UUID slotId, UUID holdId) {
        return new Slot(slotId, UUID.randomUUID(), NOW.minusSeconds(3600), NOW.minusSeconds(1800), SlotStatus.HELD, holdId, NOW.minusSeconds(60), 1);
    }

    @Test
    void expiresTheStillPendingAppointmentBehindAnExpiredHold() {
        UUID slotId = UUID.randomUUID();
        UUID holdId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        Slot slot = heldSlot(slotId, holdId);
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.findExpiredHolds(NOW)).thenReturn(List.of(slot));
        Appointment appointment = Appointment.hold(
                appointmentId, slotId, holdId, UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN, NOW.minusSeconds(900));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findBySlotIdAndHoldId(slotId, holdId)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        HoldExpiryJob job = new HoldExpiryJob(slotRepository, appointmentRepository, bookingService(slotRepository, appointmentRepository), clockProvider);

        job.expireStaleHolds();

        verify(slotRepository).release(slotId, holdId);
        verify(appointmentRepository).save(org.mockito.ArgumentMatchers.argThat(saved -> saved.isExpired() && saved.id().equals(appointmentId)));
    }

    @Test
    void skipsAnAppointmentThatIsNoLongerPendingPayment() {
        UUID slotId = UUID.randomUUID();
        UUID holdId = UUID.randomUUID();
        Slot slot = heldSlot(slotId, holdId);
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.findExpiredHolds(NOW)).thenReturn(List.of(slot));
        Appointment cancelled = Appointment
                .hold(UUID.randomUUID(), slotId, holdId, UUID.randomUUID(), UUID.randomUUID(), "VIDEO", null, Region.IN, NOW.minusSeconds(900))
                .cancel("patient request", NOW.minusSeconds(300));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findBySlotIdAndHoldId(slotId, holdId)).thenReturn(Optional.of(cancelled));
        HoldExpiryJob job = new HoldExpiryJob(slotRepository, appointmentRepository, bookingService(slotRepository, appointmentRepository), clockProvider);

        job.expireStaleHolds();

        verify(slotRepository, never()).release(any(), any());
        verify(appointmentRepository, never()).findById(any());
    }

    @Test
    void skipsASlotWithNoMatchingAppointment() {
        UUID slotId = UUID.randomUUID();
        UUID holdId = UUID.randomUUID();
        Slot slot = heldSlot(slotId, holdId);
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.findExpiredHolds(NOW)).thenReturn(List.of(slot));
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        when(appointmentRepository.findBySlotIdAndHoldId(slotId, holdId)).thenReturn(Optional.empty());
        HoldExpiryJob job = new HoldExpiryJob(slotRepository, appointmentRepository, bookingService(slotRepository, appointmentRepository), clockProvider);

        job.expireStaleHolds();

        verify(slotRepository, never()).release(any(), any());
    }

    @Test
    void doesNothingWhenNoSlotsHaveExpiredHolds() {
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.findExpiredHolds(NOW)).thenReturn(List.of());
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        HoldExpiryJob job = new HoldExpiryJob(slotRepository, appointmentRepository, bookingService(slotRepository, appointmentRepository), clockProvider);

        job.expireStaleHolds();

        verify(slotRepository, never()).release(any(), any());
    }
}
