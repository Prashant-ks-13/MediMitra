package com.medimitra.payment.application;

import com.medimitra.common.contracts.event.PaymentFailedV1;
import com.medimitra.common.contracts.event.PaymentSucceededV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.payment.PaymentErrorCodes;
import com.medimitra.payment.application.port.PaymentIntentRequest;
import com.medimitra.payment.application.port.PaymentIntentResult;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.VerifiedWebhookEvent;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.LedgerAccounts;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.PaymentMethod;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code POST /payments} and {@code GET /payments/{id}}. Deliberately does not persist a
 * bare {@code CREATED} row before calling the provider — if {@code createIntent} fails, nothing is
 * written, so {@link #existsActiveForBooking} never blocks a legitimate retry on the same booking
 * (README section 10.6: "User double-taps Pay ... one booking, one intent"). The amount is trusted
 * from the caller (the future booking-saga orchestrator, passing Scheduling's price snapshot) —
 * Payment has no pricing/catalogue logic of its own and never will, by design (section 3.2: talk
 * only to direct collaborators).
 */
public class PaymentService {

    private final PaymentRepository repository;
    private final PaymentProcessorFactory factory;
    private final LedgerService ledgerService;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public PaymentService(
            PaymentRepository repository, PaymentProcessorFactory factory, LedgerService ledgerService, EventPublisher eventPublisher,
            ClockProvider clockProvider, IdGenerator idGenerator) {
        this.repository = repository;
        this.factory = factory;
        this.ledgerService = ledgerService;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    @Transactional
    public Payment createPayment(BookingRef booking, Money amount, Region region, PaymentMethod method) {
        if (repository.existsActiveForBooking(booking.type(), booking.id())) {
            throw new ConflictException(
                    PaymentErrorCodes.LIVE_PAYMENT_ALREADY_EXISTS, "a live payment already exists for booking " + booking.id());
        }
        UUID id = idGenerator.newId();
        Instant now = clockProvider.now();
        PaymentProcessor processor = factory.forContext(region, method);
        Payment created = Payment.create(id, booking, amount, processor.provider(), region, now);
        PaymentIntentResult result = processor.createIntent(new PaymentIntentRequest(id.toString(), amount, method, booking.toString()));
        Payment pending = created.markPending(result.providerRef().providerPaymentId(), now);
        repository.save(pending);
        return pending;
    }

    public Payment getPayment(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(PaymentErrorCodes.PAYMENT_NOT_FOUND, "no payment " + id));
    }

    /**
     * Called by {@code WebhookService} once a provider webhook's signature is verified. No-op if
     * the reference is unknown, or the payment has already reached a terminal state (README
     * section 10.6: "Provider sends the same webhook three times" / out-of-order delivery) —
     * {@code ProcessedWebhookRepository}'s insert-once dedupe already stops most repeats before
     * this is even called; this is the second line of defence. {@code PENDING} webhook status
     * (card authorised, not yet captured) is applied silently — only capture/fail publish events,
     * matching README section 6's event catalogue (no "payment authorized" event exists).
     */
    @Transactional
    public void applyProviderEvent(VerifiedWebhookEvent event) {
        Optional<Payment> maybePayment = repository.findByProviderAndProviderPaymentId(event.provider(), event.providerPaymentId());
        if (maybePayment.isEmpty()) {
            return;
        }
        Payment payment = maybePayment.get();
        if (payment.isTerminal()) {
            return;
        }
        Instant now = clockProvider.now();
        switch (event.status()) {
            case PENDING -> repository.save(payment.authorize(now));
            case SUCCEEDED -> {
                Payment captured = payment.capture(event.amountMinor(), now);
                repository.save(captured);
                ledgerService.record(new LedgerTransaction(
                        LedgerAccounts.providerClearing(captured.provider()), LedgerAccounts.PATIENT_RECEIVABLES, captured.capturedMinor(),
                        captured.amount().currency(), captured.id(), "PAYMENT_CAPTURE"));
                eventPublisher.publish(EventEnvelope.<PaymentSucceededV1>builder()
                        .eventId(idGenerator.newId())
                        .eventType("succeeded")
                        .aggregateType("payment")
                        .aggregateId(captured.id().toString())
                        .region(captured.region())
                        .occurredAt(now)
                        .producer("payment")
                        .payload(new PaymentSucceededV1(
                                captured.id(), captured.booking().id(), new Money(captured.capturedMinor(), captured.amount().currency()),
                                captured.provider().name(), now))
                        .build());
            }
            case FAILED -> {
                Payment failed = payment.fail(event.eventType(), now);
                repository.save(failed);
                eventPublisher.publish(EventEnvelope.<PaymentFailedV1>builder()
                        .eventId(idGenerator.newId())
                        .eventType("failed")
                        .aggregateType("payment")
                        .aggregateId(failed.id().toString())
                        .region(failed.region())
                        .occurredAt(now)
                        .producer("payment")
                        .payload(new PaymentFailedV1(
                                failed.id(), failed.booking().id(), failed.amount(), failed.provider().name(), failed.failureReason(), now))
                        .build());
            }
            case CREATED -> {
                // A webhook never reports CREATED — that's our own pre-provider-call state. Nothing to do.
            }
        }
    }
}
