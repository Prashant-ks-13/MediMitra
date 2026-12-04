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
 * Proves {@code @PreAuthorize("hasRole('ADMIN')")} on {@link DoctorVerificationService#verify} is
 * actually wired through Spring AOP — a plain {@code new DoctorVerificationService(...)} unit test
 * never goes through the Spring-proxied bean, so it can't prove this (same reasoning as
 * {@code BookingServiceConsentEnforcementTest} for {@code @RequiresConsent}).
 */
@SpringBootTest
@ActiveProfiles("test")
class DoctorVerificationServiceAuthorizationTest {

    @Autowired
    private DoctorVerificationService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsACallerWithoutTheAdminRole() {
        authenticateAs(Set.of("DOCTOR"));

        assertThrows(AccessDeniedException.class, () -> service.verify(UUID.randomUUID()));
    }

    @Test
    void proceedsPastTheRoleCheckForAnAdmin() {
        authenticateAs(Set.of("ADMIN"));

        // No doctor exists, so this still fails — but past the role gate, not at it.
        assertThrows(ResourceNotFoundException.class, () -> service.verify(UUID.randomUUID()));
    }

    private static void authenticateAs(Set<String> roles) {
        SecurityContextHolder
                .getContext()
                .setAuthentication(new AuthenticatedPrincipal(UserId.of(UUID.randomUUID()), roles, Set.of(), Region.IN, null, null, null, null, null));
    }
}
