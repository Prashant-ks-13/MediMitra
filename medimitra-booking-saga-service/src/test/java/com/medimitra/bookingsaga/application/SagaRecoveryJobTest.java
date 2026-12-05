package com.medimitra.bookingsaga.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.bookingsaga.application.port.LabOrderClient;
import com.medimitra.bookingsaga.application.port.PaymentClient;
import com.medimitra.bookingsaga.application.port.PaymentOutcome;
import com.medimitra.bookingsaga.application.port.ProviderDirectoryClient;
import com.medimitra.bookingsaga.application.port.SagaRepository;
import com.medimitra.bookingsaga.application.port.SchedulingClient;
import com.medimitra.bookingsaga.domain.BookingSaga;
import com.medimitra.bookingsaga.domain.BookingType;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.messaging.EventPublisher;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** {@link BookingSagaOrchestrator} isn't mocked here — Mockito's inline mock maker can't instrument this project's own concrete service classes on this JVM; a real instance wired with mocked ports is used instead (same workaround as {@code HoldExpiryJobTest}). */
class SagaRecoveryJobTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:30:00Z");
    private static final Money PLACEHOLDER_AMOUNT = new Money(50_000, "INR");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private BookingSagaOrchestrator orchestrator(SagaRepository sagaRepository, PaymentClient paymentClient, SchedulingClient schedulingClient) {
        return new BookingSagaOrchestrator(
                sagaRepository, paymentClient, schedulingClient, mock(LabOrderClient.class), mock(ProviderDirectoryClient.class),
                mock(EventPublisher.class), clockProvider, new RandomIdGenerator(), PLACEHOLDER_AMOUNT, "UPI");
    }

    @Test
    void resumeStuckSagasConfirmsAStuckSagaThatPaymentNowReportsCaptured() {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        BookingSaga stuck = BookingSaga.create(
                UUID.randomUUID(), BookingType.APPOINTMENT, appointmentId, paymentId, PLACEHOLDER_AMOUNT, Region.IN, NOW.minusSeconds(600));
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findStuckPaymentCreated(eq(NOW.minusSeconds(300)))).thenReturn(List.of(stuck));
        PaymentClient paymentClient = mock(PaymentClient.class);
        when(paymentClient.fetchStatus(paymentId)).thenReturn(PaymentOutcome.CAPTURED);
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        SagaRecoveryJob job =
                new SagaRecoveryJob(sagaRepository, orchestrator(sagaRepository, paymentClient, schedulingClient), clockProvider, Duration.ofSeconds(300));

        job.resumeStuckSagas();

        verify(schedulingClient).confirm(appointmentId, paymentId);
    }

    @Test
    void resumeStuckSagasDoesNothingWhenNoneAreStuck() {
        SagaRepository sagaRepository = mock(SagaRepository.class);
        when(sagaRepository.findStuckPaymentCreated(any())).thenReturn(List.of());
        SchedulingClient schedulingClient = mock(SchedulingClient.class);
        SagaRecoveryJob job = new SagaRecoveryJob(
                sagaRepository, orchestrator(sagaRepository, mock(PaymentClient.class), schedulingClient), clockProvider, Duration.ofSeconds(300));

        job.resumeStuckSagas();

        verify(schedulingClient, never()).confirm(any(), any());
        verify(schedulingClient, never()).releaseForPaymentFailure(any(), any());
    }
}
