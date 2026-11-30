package com.medimitra.patientprofile.infrastructure.consent;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.patientprofile.application.port.ConsentPort;
import java.util.UUID;

/** Default until Consent &amp; Access exists; the real grant is created there from the {@code family-link.accepted} event instead. */
public final class NoOpConsentPort implements ConsentPort {

    @Override
    public void recordCaregiverAccess(UUID patientId, UUID caregiverUserId, Relationship relationship) {
        // intentionally no-op — see class Javadoc
    }
}
