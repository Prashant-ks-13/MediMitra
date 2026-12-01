package com.medimitra.payment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LedgerEntryTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    @Test
    void createComputesAHashCoveringPrevHash() {
        UUID referenceId = UUID.randomUUID();

        LedgerEntry entry = LedgerEntry.create(UUID.randomUUID(), "PATIENT_RECEIVABLES", 50000, 0, "INR", referenceId, "PAYMENT_CAPTURE", "GENESIS", NOW);

        assertNotNull(entry.hash());
        assertEquals("GENESIS", entry.prevHash());
    }

    @Test
    void sameFieldsWithADifferentPrevHashProduceADifferentHash() {
        UUID id = UUID.randomUUID();
        UUID referenceId = UUID.randomUUID();

        LedgerEntry first = LedgerEntry.create(id, "PATIENT_RECEIVABLES", 50000, 0, "INR", referenceId, "PAYMENT_CAPTURE", "GENESIS", NOW);
        LedgerEntry second = LedgerEntry.create(id, "PATIENT_RECEIVABLES", 50000, 0, "INR", referenceId, "PAYMENT_CAPTURE", "some-other-hash", NOW);

        assertNotEquals(first.hash(), second.hash());
    }

    @Test
    void chainingUsesThePreviousEntrysHashAsTheNextPrevHash() {
        UUID referenceId = UUID.randomUUID();
        LedgerEntry debit = LedgerEntry.create(
                UUID.randomUUID(), "PROVIDER_CLEARING:RAZORPAY", 50000, 0, "INR", referenceId, "PAYMENT_CAPTURE", "GENESIS", NOW);

        LedgerEntry credit = LedgerEntry.create(UUID.randomUUID(), "PATIENT_RECEIVABLES", 0, 50000, "INR", referenceId, "PAYMENT_CAPTURE", debit.hash(), NOW);

        assertEquals(debit.hash(), credit.prevHash());
    }
}
