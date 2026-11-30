package com.medimitra.medicalrecords.application;

import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Region;
import com.medimitra.common.core.UserId;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.common.security.ConsentClient;
import com.medimitra.medicalrecords.domain.EncounterSource;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

/**
 * Proves {@code @RequiresConsent} on {@link EncounterService#recordEncounter} is actually wired
 * through Spring AOP to a real {@code ConsentClient} call — the first real exercise of that
 * annotation in this codebase (every earlier service resolved its own "is the caller the owner"
 * check directly instead). A plain {@code new EncounterService(...)} unit test (see
 * {@code EncounterServiceTest}) cannot prove this: AOP only applies to Spring-proxied beans.
 * {@code @MockBean} (not a custom {@code @TestConfiguration}) is used specifically because it
 * overrides the autoconfigured {@code RestConsentClient} bean without a bean-name collision.
 */
@SpringBootTest
@ActiveProfiles("test")
class EncounterServiceConsentEnforcementTest {

    @Autowired
    private EncounterService encounterService;

    @MockBean
    private ConsentClient consentClient;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void proceedsWhenConsentClientAllows() {
        when(consentClient.isAllowed(any(), any(), any())).thenReturn(true);
        authenticateAs(UUID.randomUUID());

        encounterService.recordEncounter(
                UUID.randomUUID(), UUID.randomUUID(), null, Region.IN, Instant.now(), "cough", "viral, rest advised", EncounterSource.VISIT,
                List.of());
    }

    @Test
    void rejectsWhenConsentClientDenies() {
        when(consentClient.isAllowed(any(), any(), any())).thenReturn(false);
        authenticateAs(UUID.randomUUID());

        ConsentRequiredException exception = assertThrows(
                ConsentRequiredException.class,
                () -> encounterService.recordEncounter(
                        UUID.randomUUID(), UUID.randomUUID(), null, Region.IN, Instant.now(), "cough", "viral, rest advised",
                        EncounterSource.VISIT, List.of()));
        assertTrue(exception.getMessage().contains("WRITE"));
    }

    private static void authenticateAs(UUID userId) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AuthenticatedPrincipal(UserId.of(userId), Set.of("DOCTOR"), Set.of(), Region.IN, null, null, null, null, null));
    }
}
