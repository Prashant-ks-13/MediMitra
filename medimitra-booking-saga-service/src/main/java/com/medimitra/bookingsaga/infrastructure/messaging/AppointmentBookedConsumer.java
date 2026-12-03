package com.medimitra.bookingsaga.infrastructure.messaging;

import com.medimitra.bookingsaga.application.BookingSagaOrchestrator;
import com.medimitra.common.contracts.event.AppointmentBookedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;

/** Dedupe-protected handler for {@code appointment.booked} — starts the saga (README section 10.5). */
public class AppointmentBookedConsumer extends AbstractIdempotentConsumer<AppointmentBookedV1> {

    private final BookingSagaOrchestrator orchestrator;

    public AppointmentBookedConsumer(ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, BookingSagaOrchestrator orchestrator) {
        super(processedEventRepository, clockProvider);
        this.orchestrator = orchestrator;
    }

    @Override
    protected void handle(EventEnvelope<AppointmentBookedV1> event) {
        orchestrator.start(event);
    }

    @Override
    protected String consumerName() {
        return "booking-saga-appointment-booked";
    }
}
