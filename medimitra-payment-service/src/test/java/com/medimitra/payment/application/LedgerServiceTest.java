package com.medimitra.payment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.payment.application.port.LedgerRepository;
import com.medimitra.payment.domain.LedgerEntry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LedgerServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void recordSavesABalancedDebitAndCreditChainedTogether() {
        LedgerRepository repository = mock(LedgerRepository.class);
        when(repository.findLastHash()).thenReturn(Optional.of("prev-hash-1"));
        LedgerService service = new LedgerService(repository, clockProvider, new RandomIdGenerator());
        UUID referenceId = UUID.randomUUID();

        service.record(new LedgerTransaction("PROVIDER_CLEARING:RAZORPAY", "PATIENT_RECEIVABLES", 50000, "INR", referenceId, "PAYMENT_CAPTURE"));

        ArgumentCaptor<LedgerEntry> captor = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(repository, org.mockito.Mockito.times(2)).save(captor.capture());
        LedgerEntry debit = captor.getAllValues().get(0);
        LedgerEntry credit = captor.getAllValues().get(1);
        assertEquals("prev-hash-1", debit.prevHash());
        assertEquals(50000, debit.debitMinor());
        assertEquals(0, debit.creditMinor());
        assertEquals(debit.hash(), credit.prevHash());
        assertEquals(0, credit.debitMinor());
        assertEquals(50000, credit.creditMinor());
        assertEquals(referenceId, debit.referenceId());
        assertEquals(referenceId, credit.referenceId());
    }

    @Test
    void recordStartsTheChainWithGenesisWhenNothingHasBeenRecordedYet() {
        LedgerRepository repository = mock(LedgerRepository.class);
        when(repository.findLastHash()).thenReturn(Optional.empty());
        LedgerService service = new LedgerService(repository, clockProvider, new RandomIdGenerator());

        service.record(new LedgerTransaction("PROVIDER_CLEARING:RAZORPAY", "PATIENT_RECEIVABLES", 50000, "INR", UUID.randomUUID(), "PAYMENT_CAPTURE"));

        ArgumentCaptor<LedgerEntry> captor = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(repository, org.mockito.Mockito.times(2)).save(captor.capture());
        assertEquals("GENESIS", captor.getAllValues().get(0).prevHash());
    }
}
