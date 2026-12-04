package com.medimitra.providerdirectory.application;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.common.core.Region;
import com.medimitra.common.core.UserId;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.security.AuthenticatedPrincipal;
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
 * Proves {@code @PreAuthorize("hasRole('ADMIN')")} on {@link LabService#createLab} and
 * {@link LabTestItemService#addTest} is actually wired — same reasoning as
 * {@code DoctorVerificationServiceAuthorizationTest}.
 */
@SpringBootTest
@ActiveProfiles("test")
class LabAuthorizationTest {

    @Autowired
    private LabService labService;

    @Autowired
    private LabTestItemService labTestItemService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createLabRejectsACallerWithoutTheAdminRole() {
        authenticateAs(Set.of("DOCTOR"));

        assertThrows(AccessDeniedException.class, () -> labService.createLab("name", "city", null, null, false, null));
    }

    @Test
    void addTestRejectsACallerWithoutTheAdminRole() {
        authenticateAs(Set.of("DOCTOR"));

        assertThrows(AccessDeniedException.class, () -> labTestItemService.addTest(UUID.randomUUID(), "CODE", "name", 1, "INR"));
    }

    @Test
    void addTestProceedsPastTheRoleCheckForAnAdmin() {
        authenticateAs(Set.of("ADMIN"));

        // No lab exists, so this still fails — but past the role gate, not at it.
        assertThrows(ResourceNotFoundException.class, () -> labTestItemService.addTest(UUID.randomUUID(), "CODE", "name", 1, "INR"));
    }

    private static void authenticateAs(Set<String> roles) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AuthenticatedPrincipal(UserId.of(UUID.randomUUID()), roles, Set.of(), Region.IN, null, null, null, null, null));
    }
}
