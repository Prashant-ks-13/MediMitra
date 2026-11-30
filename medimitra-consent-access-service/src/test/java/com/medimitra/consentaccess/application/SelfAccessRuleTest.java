package com.medimitra.consentaccess.application;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.security.PatientOwnershipClient;
import com.medimitra.consentaccess.domain.AccessDecision;
import com.medimitra.consentaccess.domain.AccessRequest;
import com.medimitra.consentaccess.domain.ConsentAction;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SelfAccessRuleTest {

    @Test
    void allowsWhenTheActorIsTheOwner() {
        UUID patientId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        PatientOwnershipClient client = mock(PatientOwnershipClient.class);
        when(client.findOwnerUserId(patientId)).thenReturn(Optional.of(userId));
        SelfAccessRule rule = new SelfAccessRule(client);

        Optional<AccessDecision> decision = rule.evaluate(new AccessRequest(userId, patientId, ConsentAction.READ, Instant.now()), List.of());

        assertTrue(decision.isPresent());
        assertTrue(decision.get().allowed());
    }

    @Test
    void abstainsWhenTheActorIsNotTheOwner() {
        UUID patientId = UUID.randomUUID();
        PatientOwnershipClient client = mock(PatientOwnershipClient.class);
        when(client.findOwnerUserId(patientId)).thenReturn(Optional.of(UUID.randomUUID()));
        SelfAccessRule rule = new SelfAccessRule(client);

        Optional<AccessDecision> decision =
                rule.evaluate(new AccessRequest(UUID.randomUUID(), patientId, ConsentAction.READ, Instant.now()), List.of());

        assertTrue(decision.isEmpty());
    }

    @Test
    void abstainsWhenThePatientIsUnknown() {
        UUID patientId = UUID.randomUUID();
        PatientOwnershipClient client = mock(PatientOwnershipClient.class);
        when(client.findOwnerUserId(patientId)).thenReturn(Optional.empty());
        SelfAccessRule rule = new SelfAccessRule(client);

        Optional<AccessDecision> decision =
                rule.evaluate(new AccessRequest(UUID.randomUUID(), patientId, ConsentAction.READ, Instant.now()), List.of());

        assertTrue(decision.isEmpty());
    }
}
