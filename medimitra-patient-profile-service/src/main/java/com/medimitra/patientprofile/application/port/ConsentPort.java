package com.medimitra.patientprofile.application.port;

import com.medimitra.common.contracts.event.Relationship;
import java.util.UUID;

/**
 * Forward-compatible stand-in for Consent &amp; Access (README section 6), which doesn't exist yet.
 * {@code recordCaregiverAccess} is called the moment a family-link invite is accepted; the default
 * {@code NoOpConsentPort} does nothing — the real consent grant is created once Consent &amp; Access
 * exists, by consuming the {@code family-link.accepted} event this call's caller also publishes.
 */
public interface ConsentPort {
    void recordCaregiverAccess(UUID patientId, UUID caregiverUserId, Relationship relationship);
}
