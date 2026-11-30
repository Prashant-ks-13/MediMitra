package com.medimitra.consentaccess.application.port;

import com.medimitra.consentaccess.domain.Consent;

/**
 * Regional consent-validity rules (README section 11.5's {@code IndiaConsentPolicy}/
 * {@code GdprConsentPolicy}/{@code HipaaConsentPolicy}, selected per-region by a future
 * {@code RegionalComplianceFactory}). v1 ships one structural-only {@code PassThroughConsentPolicy}
 * — region-specific enforcement is deferred until a concrete rule is actually needed.
 */
public interface ConsentPolicy {
    void validate(Consent consent);
}
