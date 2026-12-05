package com.medimitra.laborder.application;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.common.core.Region;
import com.medimitra.common.core.UserId;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.laborder.application.port.SignedResultPayload;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

/**
 * Proves {@code @PreAuthorize("hasRole('LAB_STAFF')")} on {@link ResultPublishingService}'s
 * {@code publish}/{@code amend} is actually wired — same reasoning as
 * {@code LabOrderServiceAuthorizationTest}.
 */
@SpringBootTest
@ActiveProfiles("test")
class ResultPublishingServiceAuthorizationTest {

    private static final SignedResultPayload ANY_PAYLOAD = new SignedResultPayload("{\"lines\":[]}", "irrelevant");

    @Autowired
    private ResultPublishingService resultPublishingService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void publishRejectsACallerWithoutTheLabStaffRole() {
        authenticateAs(Set.of("PATIENT"));

        assertThrows(AccessDeniedException.class, () -> resultPublishingService.publish(UUID.randomUUID(), ANY_PAYLOAD));
    }

    @Test
    void amendRejectsACallerWithoutTheLabStaffRole() {
        authenticateAs(Set.of("PATIENT"));

        assertThrows(AccessDeniedException.class, () -> resultPublishingService.amend(UUID.randomUUID(), ANY_PAYLOAD, "reason"));
    }

    @Test
    void publishProceedsPastTheRoleCheckForLabStaff() {
        authenticateAs(Set.of("LAB_STAFF"));

        // No lab order exists, so this still fails — but past the role gate, not at it.
        assertThrows(ResourceNotFoundException.class, () -> resultPublishingService.publish(UUID.randomUUID(), ANY_PAYLOAD));
    }

    private static void authenticateAs(Set<String> roles) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AuthenticatedPrincipal(UserId.of(UUID.randomUUID()), roles, Set.of(), Region.IN, null, null, null, null, null));
    }
}
