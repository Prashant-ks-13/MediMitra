package com.medimitra.payment.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.payment.PaymentErrorCodes;
import com.medimitra.payment.application.port.PaymentIntentRequest;
import com.medimitra.payment.application.port.PaymentIntentResult;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.PaymentMethod;
import java.time.Instant;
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
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public PaymentService(PaymentRepository repository, PaymentProcessorFactory factory, ClockProvider clockProvider, IdGenerator idGenerator) {
        this.repository = repository;
        this.factory = factory;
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
}
