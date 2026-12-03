package com.medimitra.bookingsaga.infrastructure.messaging;

import com.medimitra.bookingsaga.application.BookingSagaOrchestrator;
import com.medimitra.common.contracts.event.PaymentFailedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;

/** Dedupe-protected handler for {@code payment.failed} — releases the held slot (README section 9). */
public class PaymentFailedConsumer extends AbstractIdempotentConsumer<PaymentFailedV1> {

    private final BookingSagaOrchestrator orchestrator;

    public PaymentFailedConsumer(ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, BookingSagaOrchestrator orchestrator) {
        super(processedEventRepository, clockProvider);
        this.orchestrator = orchestrator;
    }

    @Override
    protected void handle(EventEnvelope<PaymentFailedV1> event) {
        orchestrator.onPaymentFailed(event);
    }

    @Override
    protected String consumerName() {
        return "booking-saga-payment-failed";
    }
}
