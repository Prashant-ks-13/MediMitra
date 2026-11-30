package com.medimitra.consentaccess.application;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.consentaccess.application.port.ConsentRepository;
import com.medimitra.consentaccess.domain.AccessDecision;
import com.medimitra.consentaccess.domain.AccessRequest;
import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccessDecisionServiceTest {

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    @Test
    void firstRuleToDecideWins() {
        UUID patientId = UUID.randomUUID();
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findByPatientId(patientId)).thenReturn(List.of());
        AccessRule alwaysAllows = (request, consents) -> Optional.of(AccessDecision.allow("first"));
        AccessRule shouldNeverRun = (request, consents) -> {
            throw new AssertionError("should not be reached once an earlier rule decides");
        };
        AccessDecisionService service = new AccessDecisionService(repository, List.of(alwaysAllows, shouldNeverRun), clockProvider);

        AccessDecision decision = service.decide(UUID.randomUUID(), patientId, ConsentAction.READ);

        assertTrue(decision.allowed());
    }

    @Test
    void deniesWhenNoRuleHasAnOpinion() {
        UUID patientId = UUID.randomUUID();
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findByPatientId(patientId)).thenReturn(List.of());
        AccessRule alwaysAbstains = (request, consents) -> Optional.empty();
        AccessDecisionService service = new AccessDecisionService(repository, List.of(alwaysAbstains), clockProvider);

        AccessDecision decision = service.decide(UUID.randomUUID(), patientId, ConsentAction.READ);

        assertFalse(decision.allowed());
    }

    @Test
    void endToEndWithTheRealRuleChainAllowsTheOwnerWithNoConsentNeeded() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        com.medimitra.common.security.PatientOwnershipClient patientOwnershipClient = mock(com.medimitra.common.security.PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(ownerUserId));
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findByPatientId(patientId)).thenReturn(List.of());
        AccessDecisionService service = new AccessDecisionService(
                repository, List.of(new SelfAccessRule(patientOwnershipClient), new ConsentScopeRule()), clockProvider);

        assertTrue(service.decide(ownerUserId, patientId, ConsentAction.READ).allowed());
    }

    @Test
    void endToEndWithTheRealRuleChainAllowsAGranteeWithAnActiveConsent() {
        UUID patientId = UUID.randomUUID();
        UUID granteeId = UUID.randomUUID();
        com.medimitra.common.security.PatientOwnershipClient patientOwnershipClient = mock(com.medimitra.common.security.PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(UUID.randomUUID()));
        Consent consent = Consent.grant(
                UUID.randomUUID(), patientId, Region.IN, granteeId, GranteeType.DOCTOR, Set.of(DataScope.RECORDS), Set.of(ConsentAction.READ),
                "visit access", null, clockProvider.now());
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findByPatientId(patientId)).thenReturn(List.of(consent));
        AccessDecisionService service = new AccessDecisionService(
                repository, List.of(new SelfAccessRule(patientOwnershipClient), new ConsentScopeRule()), clockProvider);

        assertTrue(service.decide(granteeId, patientId, ConsentAction.READ).allowed());
    }

    @Test
    void endToEndWithTheRealRuleChainDeniesAStrangerWithNoConsent() {
        UUID patientId = UUID.randomUUID();
        com.medimitra.common.security.PatientOwnershipClient patientOwnershipClient = mock(com.medimitra.common.security.PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(UUID.randomUUID()));
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findByPatientId(patientId)).thenReturn(List.of());
        AccessDecisionService service = new AccessDecisionService(
                repository, List.of(new SelfAccessRule(patientOwnershipClient), new ConsentScopeRule()), clockProvider);

        assertFalse(service.decide(UUID.randomUUID(), patientId, ConsentAction.READ).allowed());
    }
}
