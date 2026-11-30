package com.medimitra.consentaccess.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConsentTest {

    private Consent granted(Instant now, Instant validUntil) {
        return Consent.grant(
                UUID.randomUUID(), UUID.randomUUID(), Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                Set.of(ConsentAction.READ), "family caregiving", validUntil, now);
    }

    @Test
    void grantStartsActiveWithGrantedAtEqualToUpdatedAt() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Consent consent = granted(now, null);

        assertEquals(ConsentStatus.ACTIVE, consent.status());
        assertEquals(now, consent.grantedAt());
        assertEquals(now, consent.updatedAt());
        assertFalse(consent.isRevoked());
    }

    @Test
    void isActiveIgnoresValidUntilWhenNull() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Consent consent = granted(now, null);

        assertTrue(consent.isActive(now.plusSeconds(1_000_000)));
    }

    @Test
    void isActiveRespectsValidUntil() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Consent consent = granted(now, now.plusSeconds(60));

        assertTrue(consent.isActive(now.plusSeconds(30)));
        assertFalse(consent.isActive(now.plusSeconds(120)));
    }

    @Test
    void revokeFlipsStatusAndBumpsUpdatedAtWithoutTouchingGrantedAt() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Consent consent = granted(now, null);
        Instant later = now.plusSeconds(60);

        Consent revoked = consent.revoke(later);

        assertEquals(ConsentStatus.REVOKED, revoked.status());
        assertEquals(now, revoked.grantedAt());
        assertEquals(later, revoked.updatedAt());
        assertTrue(revoked.isRevoked());
        assertFalse(revoked.isActive(later));
    }

    @Test
    void coversRequiresActiveStatusAndTheSpecificAction() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Consent consent = granted(now, null);

        assertTrue(consent.covers(ConsentAction.READ, now));
        assertFalse(consent.covers(ConsentAction.WRITE, now));
        assertFalse(consent.revoke(now).covers(ConsentAction.READ, now));
    }
}
