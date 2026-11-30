package com.medimitra.patientprofile.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.contracts.event.Relationship;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FamilyLinkTest {

    @Test
    void invitedStartsPendingWithNoCaregiverYet() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        FamilyLink link = FamilyLink.invited(
                UUID.randomUUID(), UUID.randomUUID(), "caregiver@b.com", Relationship.CHILD, "hash", now.plusSeconds(60), now);

        assertEquals(FamilyLinkStatus.PENDING, link.status());
        assertNull(link.caregiverUserId());
        assertTrue(link.isPending());
        assertFalse(link.invitationExpired(now));
        assertTrue(link.invitationExpired(now.plusSeconds(120)));
    }

    @Test
    void acceptRecordsTheCaregiverAndClearsTheToken() {
        Instant invitedAt = Instant.parse("2026-01-01T00:00:00Z");
        Instant acceptedAt = invitedAt.plusSeconds(30);
        UUID caregiverUserId = UUID.randomUUID();
        FamilyLink link = FamilyLink.invited(
                UUID.randomUUID(), UUID.randomUUID(), "caregiver@b.com", Relationship.PARENT, "hash", invitedAt.plusSeconds(60), invitedAt);

        FamilyLink accepted = link.accept(caregiverUserId, acceptedAt);

        assertEquals(FamilyLinkStatus.ACCEPTED, accepted.status());
        assertEquals(caregiverUserId, accepted.caregiverUserId());
        assertNull(accepted.invitationTokenHash());
        assertEquals(acceptedAt, accepted.respondedAt());
        assertFalse(accepted.isPending());
    }

    @Test
    void removeFlipsStatusWithoutTouchingTheCaregiver() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UUID caregiverUserId = UUID.randomUUID();
        FamilyLink accepted = FamilyLink
                .invited(UUID.randomUUID(), UUID.randomUUID(), "caregiver@b.com", Relationship.SPOUSE, "hash", now.plusSeconds(60), now)
                .accept(caregiverUserId, now.plusSeconds(10));

        FamilyLink removed = accepted.remove(now.plusSeconds(20));

        assertEquals(FamilyLinkStatus.REMOVED, removed.status());
        assertEquals(caregiverUserId, removed.caregiverUserId());
    }
}
