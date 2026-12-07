package com.medimitra.notification.infrastructure.messaging;

import com.medimitra.common.contracts.event.LabOrderBookedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.common.security.PatientOwnershipClient;
import com.medimitra.notification.application.NotificationService;
import com.medimitra.notification.domain.LabOrderBookedMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dedupe-protected handler for {@code lab_order.booked} (README section 9.8's sequence diagram —
 * the Kafka topics/consumers master table at section 6 omits this row, flagging the inconsistency
 * rather than silently resolving it one way or the other). {@code patientId} here is Patient
 * Profile's own aggregate id, not a user id — resolved via {@code common-security}'s
 * {@link PatientOwnershipClient}, same hop {@code AppointmentBookedConsumer} doesn't need since it
 * has a real {@code bookedBy} user id directly on its event.
 */
public class LabOrderBookedConsumer extends AbstractIdempotentConsumer<LabOrderBookedV1> {

    private static final Logger log = LoggerFactory.getLogger(LabOrderBookedConsumer.class);

    private final NotificationService notificationService;
    private final PatientOwnershipClient patientOwnershipClient;

    public LabOrderBookedConsumer(
            ProcessedEventRepository processedEventRepository,
            ClockProvider clockProvider,
            NotificationService notificationService,
            PatientOwnershipClient patientOwnershipClient) {
        super(processedEventRepository, clockProvider);
        this.notificationService = notificationService;
        this.patientOwnershipClient = patientOwnershipClient;
    }

    @Override
    protected void handle(EventEnvelope<LabOrderBookedV1> event) {
        LabOrderBookedV1 payload = event.payload();
        patientOwnershipClient
                .findOwnerUserId(payload.patientId())
                .ifPresentOrElse(
                        userId -> notificationService.send(
                                new LabOrderBookedMessage(userId, event.region(), payload.labOrderId(), payload.bookedAt())),
                        () -> log.info("skipping lab_order.booked notification: no owner found for patient {}", payload.patientId()));
    }

    @Override
    protected String consumerName() {
        return "notification-lab-order-booked";
    }
}
