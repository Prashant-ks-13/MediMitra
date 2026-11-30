package com.medimitra.payment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.payment.application.port.PaymentIntentRequest;
import com.medimitra.payment.application.port.PaymentIntentResult;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.application.port.ProviderPaymentRef;
import com.medimitra.payment.application.port.ProviderPaymentStatus;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.PaymentMethod;
import com.medimitra.payment.domain.PaymentStatus;
import com.medimitra.payment.domain.ProviderType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plain unit test — {@code PaymentProcessorFactory} is given a fake single-processor factory so no real HTTP/resilience4j wiring is needed here. */
class PaymentServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private PaymentProcessorFactory factoryReturning(PaymentProcessor processor) {
        return new PaymentProcessorFactory(
                java.util.List.of(processor), new PaymentRoutingConfig(java.util.Map.of(Region.IN, processor.provider())));
    }

    @Test
    void createPaymentCallsTheProcessorAndSavesAPendingPayment() {
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        UUID providerPaymentId = UUID.randomUUID();
        when(processor.createIntent(any())).thenReturn(
                new PaymentIntentResult(new ProviderPaymentRef(ProviderType.RAZORPAY, providerPaymentId.toString()), ProviderPaymentStatus.PENDING));
        PaymentRepository repository = mock(PaymentRepository.class);
        PaymentService service = new PaymentService(repository, factoryReturning(processor), clockProvider, new RandomIdGenerator());
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());
        Money amount = new Money(50000, "INR");

        Payment payment = service.createPayment(booking, amount, Region.IN, PaymentMethod.UPI);

        assertEquals(PaymentStatus.PENDING, payment.status());
        assertEquals(providerPaymentId.toString(), payment.providerPaymentId());
        assertEquals(booking, payment.booking());
        verify(repository).save(payment);
    }

    @Test
    void createPaymentRejectsWhenALivePaymentAlreadyExistsForTheBooking() {
        PaymentRepository repository = mock(PaymentRepository.class);
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());
        when(repository.existsActiveForBooking(booking.type(), booking.id())).thenReturn(true);
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentService service = new PaymentService(repository, factoryReturning(processor), clockProvider, new RandomIdGenerator());

        assertThrows(
                ConflictException.class,
                () -> service.createPayment(booking, new Money(50000, "INR"), Region.IN, PaymentMethod.UPI));
        verify(processor, never()).createIntent(any(PaymentIntentRequest.class));
    }

    @Test
    void createPaymentDoesNotPersistAnythingWhenTheProviderCallFails() {
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        when(processor.createIntent(any())).thenThrow(new RuntimeException("provider down"));
        PaymentRepository repository = mock(PaymentRepository.class);
        PaymentService service = new PaymentService(repository, factoryReturning(processor), clockProvider, new RandomIdGenerator());
        BookingRef booking = new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID());

        assertThrows(RuntimeException.class, () -> service.createPayment(booking, new Money(50000, "INR"), Region.IN, PaymentMethod.UPI));

        verify(repository, never()).save(any());
    }

    @Test
    void getPaymentReturnsTheStoredPayment() {
        UUID id = UUID.randomUUID();
        Payment payment = Payment.create(id, new BookingRef(BookingType.APPOINTMENT, UUID.randomUUID()), new Money(50000, "INR"),
                ProviderType.RAZORPAY, Region.IN, NOW);
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(payment));
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentService service = new PaymentService(repository, factoryReturning(processor), clockProvider, new RandomIdGenerator());

        assertEquals(payment, service.getPayment(id));
    }

    @Test
    void getPaymentRejectsWhenNoSuchPaymentExists() {
        UUID id = UUID.randomUUID();
        PaymentRepository repository = mock(PaymentRepository.class);
        when(repository.findById(id)).thenReturn(Optional.empty());
        PaymentProcessor processor = mock(PaymentProcessor.class);
        when(processor.provider()).thenReturn(ProviderType.RAZORPAY);
        PaymentService service = new PaymentService(repository, factoryReturning(processor), clockProvider, new RandomIdGenerator());

        assertThrows(ResourceNotFoundException.class, () -> service.getPayment(id));
    }
}
