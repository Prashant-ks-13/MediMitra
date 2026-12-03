package com.medimitra.bookingsaga.infrastructure.messaging;

import com.medimitra.bookingsaga.application.BookingSagaOrchestrator;
import com.medimitra.common.contracts.event.PaymentSucceededV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;

/** Dedupe-protected handler for {@code payment.succeeded} — resumes the saga by confirming the booking (README section 10.5). */
public class PaymentSucceededConsumer extends AbstractIdempotentConsumer<PaymentSucceededV1> {

    private final BookingSagaOrchestrator orchestrator;

    public PaymentSucceededConsumer(ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, BookingSagaOrchestrator orchestrator) {
        super(processedEventRepository, clockProvider);
        this.orchestrator = orchestrator;
    }

    @Override
    protected void handle(EventEnvelope<PaymentSucceededV1> event) {
        orchestrator.onPaymentSucceeded(event);
    }

    @Override
    protected String consumerName() {
        return "booking-saga-payment-succeeded";
    }
}
