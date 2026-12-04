package com.medimitra.providerdirectory.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DoctorTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    @Test
    void pendingStartsWithNoProfileDataAndPendingStatus() {
        UUID id = UUID.randomUUID();
        Doctor doctor = Doctor.pending(id, Region.IN, NOW);

        assertEquals(VerificationStatus.PENDING, doctor.status());
        assertTrue(doctor.isPending());
        assertNull(doctor.licenceNumber());
        assertTrue(doctor.specialties().isEmpty());
    }

    @Test
    void withProfileFillsInDetailsWithoutChangingStatus() {
        Doctor doctor = Doctor.pending(UUID.randomUUID(), Region.IN, NOW);
        UUID clinicId = UUID.randomUUID();

        Doctor updated =
                doctor.withProfile("LIC-123", Set.of("CARDIOLOGY"), Set.of(clinicId), Set.of("en"), new Money(50000, "INR"), NOW.plusSeconds(60));

        assertEquals("LIC-123", updated.licenceNumber());
        assertEquals(Set.of("CARDIOLOGY"), updated.specialties());
        assertEquals(Set.of(clinicId), updated.clinicIds());
        assertEquals(new Money(50000, "INR"), updated.consultationFee());
        assertEquals(VerificationStatus.PENDING, updated.status());
    }

    @Test
    void verifyMovesToVerifiedAndClearsRejectionReason() {
        Doctor doctor = Doctor.pending(UUID.randomUUID(), Region.IN, NOW).reject("stale", NOW.plusSeconds(10));

        Doctor verified = doctor.verify(NOW.plusSeconds(20));

        assertEquals(VerificationStatus.VERIFIED, verified.status());
        assertNull(verified.rejectionReason());
    }

    @Test
    void rejectMovesToRejectedAndRecordsTheReason() {
        Doctor doctor = Doctor.pending(UUID.randomUUID(), Region.IN, NOW);

        Doctor rejected = doctor.reject("bad licence", NOW.plusSeconds(10));

        assertEquals(VerificationStatus.REJECTED, rejected.status());
        assertEquals("bad licence", rejected.rejectionReason());
    }

    @Test
    void isOwnedByComparesIdDirectlySinceIdIsTheUserId() {
        UUID id = UUID.randomUUID();
        Doctor doctor = Doctor.pending(id, Region.IN, NOW);

        assertTrue(doctor.isOwnedBy(id));
        assertFalse(doctor.isOwnedBy(UUID.randomUUID()));
    }
}
