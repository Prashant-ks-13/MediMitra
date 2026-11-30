package com.medimitra.scheduling.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.scheduling.application.port.AppointmentRepository;
import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.Appointment;
import com.medimitra.scheduling.domain.Slot;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * README section 11.9's {@code HoldExpiryJob}: finds slots whose hold has timed out, releases
 * them back to {@code OPEN}, and expires their still-{@code PENDING_PAYMENT} appointment via
 * {@link BookingService#expireHold}. Mirrors {@code OutboxRelay}'s
 * {@code @Scheduled(fixedDelayString = ...)} polling pattern — see that class's Javadoc.
 */
public class HoldExpiryJob {

    private final SlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final BookingService bookingService;
    private final ClockProvider clockProvider;

    public HoldExpiryJob(
            SlotRepository slotRepository, AppointmentRepository appointmentRepository, BookingService bookingService,
            ClockProvider clockProvider) {
        this.slotRepository = slotRepository;
        this.appointmentRepository = appointmentRepository;
        this.bookingService = bookingService;
        this.clockProvider = clockProvider;
    }

    @Scheduled(fixedDelayString = "${medimitra.scheduling.booking.hold-expiry-fixed-delay-ms:2000}")
    public void expireStaleHolds() {
        Instant now = clockProvider.now();
        for (Slot slot : slotRepository.findExpiredHolds(now)) {
            appointmentRepository
                    .findBySlotIdAndHoldId(slot.id(), slot.holdId())
                    .filter(Appointment::isPendingPayment)
                    .ifPresent(appointment -> bookingService.expireHold(appointment.id()));
        }
    }
}
