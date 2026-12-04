package com.medimitra.bookingsaga.application;

import com.medimitra.bookingsaga.application.port.SagaRepository;
import com.medimitra.bookingsaga.domain.BookingSaga;
import com.medimitra.common.core.ClockProvider;
import java.time.Duration;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * README section 10.6's "Orchestrator crashes mid-saga" row: finds sagas still
 * {@code PAYMENT_CREATED} past {@code stuckAfter} — no {@code payment.succeeded}/
 * {@code payment.failed} ever arrived, whether from a lost event or the orchestrator itself
 * having crashed — and resumes each via {@link BookingSagaOrchestrator#resume}. Mirrors
 * {@code OutboxRelay}/{@code HoldExpiryJob}'s {@code @Scheduled(fixedDelayString = ...)} polling
 * pattern — see those classes' Javadoc.
 */
public class SagaRecoveryJob {

    private final SagaRepository sagaRepository;
    private final BookingSagaOrchestrator orchestrator;
    private final ClockProvider clockProvider;
    private final Duration stuckAfter;

    public SagaRecoveryJob(SagaRepository sagaRepository, BookingSagaOrchestrator orchestrator, ClockProvider clockProvider, Duration stuckAfter) {
        this.sagaRepository = sagaRepository;
        this.orchestrator = orchestrator;
        this.clockProvider = clockProvider;
        this.stuckAfter = stuckAfter;
    }

    @Scheduled(fixedDelayString = "${medimitra.booking-saga.recovery.fixed-delay-ms:30000}")
    public void resumeStuckSagas() {
        Instant olderThan = clockProvider.now().minus(stuckAfter);
        for (BookingSaga saga : sagaRepository.findStuckPaymentCreated(olderThan)) {
            orchestrator.resume(saga);
        }
    }
}
