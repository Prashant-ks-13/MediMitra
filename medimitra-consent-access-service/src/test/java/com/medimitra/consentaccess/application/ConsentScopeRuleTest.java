package com.medimitra.consentaccess.application;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Region;
import com.medimitra.consentaccess.domain.AccessDecision;
import com.medimitra.consentaccess.domain.AccessRequest;
import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConsentScopeRuleTest {

    private final ConsentScopeRule rule = new ConsentScopeRule();
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");

    private Consent consentFor(UUID granteeId, ConsentAction action) {
        return Consent.grant(
                UUID.randomUUID(), UUID.randomUUID(), Region.IN, granteeId, GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                Set.of(action), "purpose", null, now);
    }

    @Test
    void allowsWhenAnActiveConsentCoversTheAction() {
        UUID granteeId = UUID.randomUUID();
        Consent consent = consentFor(granteeId, ConsentAction.READ);

        Optional<AccessDecision> decision = rule.evaluate(
                new AccessRequest(granteeId, consent.patientId(), ConsentAction.READ, now), List.of(consent));

        assertTrue(decision.isPresent());
        assertTrue(decision.get().allowed());
    }

    @Test
    void abstainsWhenNoConsentCoversTheAction() {
        UUID granteeId = UUID.randomUUID();
        Consent consent = consentFor(granteeId, ConsentAction.READ);

        Optional<AccessDecision> decision = rule.evaluate(
                new AccessRequest(granteeId, consent.patientId(), ConsentAction.WRITE, now), List.of(consent));

        assertFalse(decision.isPresent());
    }

    @Test
    void abstainsWhenTheConsentIsRevoked() {
        UUID granteeId = UUID.randomUUID();
        Consent revoked = consentFor(granteeId, ConsentAction.READ).revoke(now);

        Optional<AccessDecision> decision = rule.evaluate(
                new AccessRequest(granteeId, revoked.patientId(), ConsentAction.READ, now), List.of(revoked));

        assertFalse(decision.isPresent());
    }

    @Test
    void abstainsWhenThereAreNoConsentsAtAll() {
        Optional<AccessDecision> decision =
                rule.evaluate(new AccessRequest(UUID.randomUUID(), UUID.randomUUID(), ConsentAction.READ, now), List.of());

        assertFalse(decision.isPresent());
    }
}
