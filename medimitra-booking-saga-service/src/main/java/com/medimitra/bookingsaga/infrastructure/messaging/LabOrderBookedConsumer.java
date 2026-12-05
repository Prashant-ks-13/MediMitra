package com.medimitra.bookingsaga.infrastructure.messaging;

import com.medimitra.bookingsaga.application.BookingSagaOrchestrator;
import com.medimitra.common.contracts.event.LabOrderBookedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;

/** Dedupe-protected handler for {@code lab_order.booked} — starts the saga, same as {@code AppointmentBookedConsumer}. */
public class LabOrderBookedConsumer extends AbstractIdempotentConsumer<LabOrderBookedV1> {

    private final BookingSagaOrchestrator orchestrator;

    public LabOrderBookedConsumer(ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, BookingSagaOrchestrator orchestrator) {
        super(processedEventRepository, clockProvider);
        this.orchestrator = orchestrator;
    }

    @Override
    protected void handle(EventEnvelope<LabOrderBookedV1> event) {
        orchestrator.startLabOrder(event);
    }

    @Override
    protected String consumerName() {
        return "booking-saga-lab-order-booked";
    }
}
