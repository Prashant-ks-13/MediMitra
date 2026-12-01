package com.medimitra.payment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefundTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private Refund requested() {
        return Refund.request(UUID.randomUUID(), UUID.randomUUID(), "LATE_PAYMENT:booking-1", 50000, NOW);
    }

    @Test
    void requestStartsAsRequested() {
        Refund refund = requested();

        assertEquals(RefundStatus.REQUESTED, refund.status());
        assertEquals(0, refund.attempts());
        assertFalse(refund.isTerminal());
    }

    @Test
    void rejectMovesToRejectedAndIsTerminal() {
        Refund rejected = requested().reject(NOW.plusSeconds(1));

        assertEquals(RefundStatus.REJECTED, rejected.status());
        assertTrue(rejected.isTerminal());
    }

    @Test
    void approveThenSubmitThenSucceedRecordsTheProviderRefundId() {
        Refund refund = requested().approve(NOW.plusSeconds(1)).submit(NOW.plusSeconds(2)).succeed("rfnd_abc", NOW.plusSeconds(3));

        assertEquals(RefundStatus.SUCCEEDED, refund.status());
        assertEquals("rfnd_abc", refund.providerRefundId());
        assertTrue(refund.isTerminal());
    }

    @Test
    void failSchedulesARetryWhenAttemptsRemain() {
        Refund submitted = requested().approve(NOW.plusSeconds(1)).submit(NOW.plusSeconds(2));

        Refund failed = submitted.fail("provider timeout", 3, NOW.plusSeconds(3));

        assertEquals(RefundStatus.RETRY_SCHEDULED, failed.status());
        assertEquals(1, failed.attempts());
        assertEquals("provider timeout", failed.failureReason());
    }

    @Test
    void failEscalatesToManualReviewOnceAttemptsAreExhausted() {
        Refund refund = requested().approve(NOW.plusSeconds(1)).submit(NOW.plusSeconds(2));
        refund = refund.fail("e1", 2, NOW.plusSeconds(3)); // attempts=1, RETRY_SCHEDULED
        refund = refund.submit(NOW.plusSeconds(4));

        refund = refund.fail("e2", 2, NOW.plusSeconds(5));

        assertEquals(RefundStatus.MANUAL_REVIEW, refund.status());
        assertEquals(2, refund.attempts());
    }

    @Test
    void resolveManuallyMovesAManualReviewRefundToSucceeded() {
        Refund refund = requested().approve(NOW.plusSeconds(1)).submit(NOW.plusSeconds(2)).fail("e1", 1, NOW.plusSeconds(3));

        Refund resolved = refund.resolveManually(NOW.plusSeconds(4));

        assertEquals(RefundStatus.SUCCEEDED, resolved.status());
        assertTrue(resolved.isTerminal());
    }

    @Test
    void withProviderRefundIdRecordsTheReferenceWithoutChangingStatus() {
        Refund submitted = requested().approve(NOW.plusSeconds(1)).submit(NOW.plusSeconds(2));

        Refund acknowledged = submitted.withProviderRefundId("rfnd_abc", NOW.plusSeconds(3));

        assertEquals(RefundStatus.SUBMITTED, acknowledged.status());
        assertEquals("rfnd_abc", acknowledged.providerRefundId());
    }
}
