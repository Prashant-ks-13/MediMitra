package com.medimitra.notification.infrastructure.messaging;

import com.medimitra.common.contracts.event.AppointmentBookedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.notification.application.NotificationService;
import com.medimitra.notification.domain.AppointmentReminderMessage;

/**
 * Dedupe-protected handler for {@code appointment.booked} (README section 11.12's booking
 * confirmation). {@code bookedBy} is already a real Identity &amp; Access user id — unlike
 * {@code patientId} elsewhere, no {@code PatientOwnershipClient} hop is needed here.
 */
public class AppointmentBookedConsumer extends AbstractIdempotentConsumer<AppointmentBookedV1> {

    private final NotificationService notificationService;

    public AppointmentBookedConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, NotificationService notificationService) {
        super(processedEventRepository, clockProvider);
        this.notificationService = notificationService;
    }

    @Override
    protected void handle(EventEnvelope<AppointmentBookedV1> event) {
        AppointmentBookedV1 payload = event.payload();
        notificationService.send(
                new AppointmentReminderMessage(payload.bookedBy(), event.region(), payload.appointmentId(), payload.bookedAt()));
    }

    @Override
    protected String consumerName() {
        return "notification-appointment-booked";
    }
}
