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
import java.math.BigDecimal;
import java.time.Instant;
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
 * Proves {@code @RequiresConsent} on {@link ObservationService#recordObservation} is actually
 * wired through Spring AOP to a real {@code ConsentClient} call — see
 * {@code EncounterServiceConsentEnforcementTest}'s Javadoc for why a plain unit test cannot prove this.
 */
@SpringBootTest
@ActiveProfiles("test")
class ObservationServiceConsentEnforcementTest {

    @Autowired
    private ObservationService observationService;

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

        observationService.recordObservation(
                UUID.randomUUID(), Region.IN, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", null, null, Instant.now(), null);
    }

    @Test
    void rejectsWhenConsentClientDenies() {
        when(consentClient.isAllowed(any(), any(), any())).thenReturn(false);
        authenticateAs(UUID.randomUUID());

        ConsentRequiredException exception = assertThrows(
                ConsentRequiredException.class,
                () -> observationService.recordObservation(
                        UUID.randomUUID(), Region.IN, "HBA1C", "Hemoglobin A1c", new BigDecimal("5.5"), "%", null, null, Instant.now(), null));
        assertTrue(exception.getMessage().contains("WRITE"));
    }

    private static void authenticateAs(UUID userId) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AuthenticatedPrincipal(UserId.of(userId), Set.of("DOCTOR"), Set.of(), Region.IN, null, null, null, null, null));
    }
}
