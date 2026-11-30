package com.medimitra.medicalrecords.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RecordVersionTest {

    @Test
    void snapshotComputesAStableContentHash() {
        UUID entityId = UUID.randomUUID();
        UUID changedBy = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");

        RecordVersion first = RecordVersion.snapshot(UUID.randomUUID(), "observation", entityId, "{\"value\":5.5}", changedBy, "typo fix", now);
        RecordVersion same = RecordVersion.snapshot(UUID.randomUUID(), "observation", entityId, "{\"value\":5.5}", changedBy, "typo fix", now);
        RecordVersion different = RecordVersion.snapshot(UUID.randomUUID(), "observation", entityId, "{\"value\":9.0}", changedBy, "typo fix", now);

        assertEquals(first.contentHash(), same.contentHash());
        assertNotEquals(first.contentHash(), different.contentHash());
    }
}
