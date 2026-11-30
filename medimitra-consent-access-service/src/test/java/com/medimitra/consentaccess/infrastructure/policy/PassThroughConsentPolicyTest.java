package com.medimitra.consentaccess.infrastructure.policy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.DomainValidationException;
import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PassThroughConsentPolicyTest {

    private final PassThroughConsentPolicy policy = new PassThroughConsentPolicy();
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");

    private Consent consentWith(Set<DataScope> scopes, Set<ConsentAction> actions, Instant validUntil) {
        return Consent.grant(
                UUID.randomUUID(), UUID.randomUUID(), Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, scopes, actions,
                "family caregiving", validUntil, now);
    }

    @Test
    void acceptsAWellFormedConsent() {
        assertDoesNotThrow(() -> policy.validate(consentWith(Set.of(DataScope.RECORDS), Set.of(ConsentAction.READ), now.plusSeconds(60))));
    }

    @Test
    void acceptsNoExpiry() {
        assertDoesNotThrow(() -> policy.validate(consentWith(Set.of(DataScope.RECORDS), Set.of(ConsentAction.READ), null)));
    }

    @Test
    void rejectsEmptyScopes() {
        assertThrows(DomainValidationException.class, () -> policy.validate(consentWith(Set.of(), Set.of(ConsentAction.READ), null)));
    }

    @Test
    void rejectsEmptyActions() {
        assertThrows(DomainValidationException.class, () -> policy.validate(consentWith(Set.of(DataScope.RECORDS), Set.of(), null)));
    }

    @Test
    void rejectsAValidUntilAlreadyInThePast() {
        assertThrows(
                DomainValidationException.class,
                () -> policy.validate(consentWith(Set.of(DataScope.RECORDS), Set.of(ConsentAction.READ), now.minusSeconds(1))));
    }
}
