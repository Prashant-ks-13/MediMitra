package com.medimitra.medicalrecords.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Region;
import com.medimitra.common.core.UserId;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.common.security.ConsentClient;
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
 * Proves {@code @RequiresConsent(action = "READ")} on {@link TimelineQueryService} is actually
 * wired through Spring AOP — the first real exercise of a READ-action consent check in this
 * codebase (the other two services in this module only ever checked WRITE). Same {@code @MockBean}
 * technique as {@code EncounterServiceConsentEnforcementTest} — see that class's Javadoc for why.
 */
@SpringBootTest
@ActiveProfiles("test")
class TimelineQueryServiceConsentEnforcementTest {

    @Autowired
    private TimelineQueryService timelineQueryService;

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

        timelineQueryService.timeline(UUID.randomUUID(), null, null);
        timelineQueryService.observations(UUID.randomUUID(), null);
    }

    @Test
    void rejectsTimelineWhenConsentClientDenies() {
        when(consentClient.isAllowed(any(), any(), any())).thenReturn(false);
        authenticateAs(UUID.randomUUID());

        ConsentRequiredException exception =
                assertThrows(ConsentRequiredException.class, () -> timelineQueryService.timeline(UUID.randomUUID(), null, null));
        assertTrue(exception.getMessage().contains("READ"));
    }

    @Test
    void rejectsObservationsWhenConsentClientDenies() {
        when(consentClient.isAllowed(any(), any(), any())).thenReturn(false);
        authenticateAs(UUID.randomUUID());

        assertThrows(ConsentRequiredException.class, () -> timelineQueryService.observations(UUID.randomUUID(), null));
    }

    private static void authenticateAs(UUID userId) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AuthenticatedPrincipal(UserId.of(userId), Set.of("PATIENT"), Set.of(), Region.IN, null, null, null, null, null));
    }
}
