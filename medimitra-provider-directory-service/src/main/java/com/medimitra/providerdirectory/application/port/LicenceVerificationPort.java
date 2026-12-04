package com.medimitra.providerdirectory.application.port;

import com.medimitra.common.core.Region;

/**
 * Checks a doctor's medical licence before {@code DoctorVerificationService.verify} marks them
 * {@code VERIFIED}. No real licence-registry integration is documented or available yet (unlike,
 * say, Keycloak for identity) — the default adapter does a structural check only, same deferred-
 * dependency shape as Consent &amp; Access's {@code PassThroughConsentPolicy}.
 */
public interface LicenceVerificationPort {

    boolean isValid(String licenceNumber, Region region);
}
