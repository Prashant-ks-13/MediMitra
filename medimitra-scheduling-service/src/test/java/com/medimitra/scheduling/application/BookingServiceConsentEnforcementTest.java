package com.medimitra.scheduling.application;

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
 * Proves {@code @RequiresConsent} on {@link BookingService#hold} is actually wired through Spring
 * AOP to a real {@code ConsentClient} call — see medical-records'
 * {@code EncounterServiceConsentEnforcementTest} Javadoc for why a plain unit test can't prove this.
 */
@SpringBootTest
@ActiveProfiles("test")
class BookingServiceConsentEnforcementTest {

    @Autowired
    private BookingService bookingService;

    @MockBean
    private ConsentClient consentClient;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void proceedsPastTheConsentCheckWhenConsentClientAllows() {
        when(consentClient.isAllowed(any(), any(), any())).thenReturn(true);
        authenticateAs(UUID.randomUUID());

        // No slot exists, so this still fails — but past the consent gate, not at it.
        assertThrows(
                RuntimeException.class,
                () -> bookingService.hold(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), Region.IN, "VIDEO", null));
    }

    @Test
    void rejectsWhenConsentClientDenies() {
        when(consentClient.isAllowed(any(), any(), any())).thenReturn(false);
        authenticateAs(UUID.randomUUID());

        ConsentRequiredException exception = assertThrows(
                ConsentRequiredException.class,
                () -> bookingService.hold(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), Region.IN, "VIDEO", null));
        assertTrue(exception.getMessage().contains("BOOK_ON_BEHALF"));
    }

    private static void authenticateAs(UUID userId) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AuthenticatedPrincipal(UserId.of(userId), Set.of("PATIENT"), Set.of(), Region.IN, null, null, null, null, null));
    }
}
