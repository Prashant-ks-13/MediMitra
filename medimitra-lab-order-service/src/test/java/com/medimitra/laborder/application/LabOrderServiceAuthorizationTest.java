package com.medimitra.laborder.application;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.common.core.Region;
import com.medimitra.common.core.UserId;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.security.AuthenticatedPrincipal;
import java.time.Instant;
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
 * Proves {@code @PreAuthorize("hasRole('LAB_STAFF')")} on {@link LabOrderService}'s
 * collection/sample-tracking methods is actually wired — same reasoning as Provider Directory's
 * {@code LabAuthorizationTest}.
 */
@SpringBootTest
@ActiveProfiles("test")
class LabOrderServiceAuthorizationTest {

    @Autowired
    private LabOrderService labOrderService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void assignCollectionRejectsACallerWithoutTheLabStaffRole() {
        authenticateAs(Set.of("PATIENT"));

        assertThrows(AccessDeniedException.class, () -> labOrderService.assignCollection(UUID.randomUUID(), Instant.now()));
    }

    @Test
    void markCollectedRejectsACallerWithoutTheLabStaffRole() {
        authenticateAs(Set.of("PATIENT"));

        assertThrows(AccessDeniedException.class, () -> labOrderService.markCollected(UUID.randomUUID(), "BC-1"));
    }

    @Test
    void receiveSampleRejectsACallerWithoutTheLabStaffRole() {
        authenticateAs(Set.of("PATIENT"));

        assertThrows(AccessDeniedException.class, () -> labOrderService.receiveSample(UUID.randomUUID()));
    }

    @Test
    void rejectSampleRejectsACallerWithoutTheLabStaffRole() {
        authenticateAs(Set.of("PATIENT"));

        assertThrows(AccessDeniedException.class, () -> labOrderService.rejectSample(UUID.randomUUID(), "hemolyzed"));
    }

    @Test
    void assignCollectionProceedsPastTheRoleCheckForLabStaff() {
        authenticateAs(Set.of("LAB_STAFF"));

        // No lab order exists, so this still fails — but past the role gate, not at it.
        assertThrows(ResourceNotFoundException.class, () -> labOrderService.assignCollection(UUID.randomUUID(), Instant.now()));
    }

    private static void authenticateAs(Set<String> roles) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AuthenticatedPrincipal(UserId.of(UUID.randomUUID()), roles, Set.of(), Region.IN, null, null, null, null, null));
    }
}
