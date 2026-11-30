package com.medimitra.consentaccess.infrastructure.policy;

import com.medimitra.common.core.exception.DomainValidationException;
import com.medimitra.consentaccess.ConsentErrorCodes;
import com.medimitra.consentaccess.application.port.ConsentPolicy;
import com.medimitra.consentaccess.domain.Consent;

/**
 * v1 default: structural validation only (non-empty scopes/actions, {@code validUntil} not already
 * in the past). No region-specific India/EU/US rules yet — see {@link ConsentPolicy}'s Javadoc for why.
 */
public final class PassThroughConsentPolicy implements ConsentPolicy {

    @Override
    public void validate(Consent consent) {
        if (consent.scopes().isEmpty()) {
            throw new DomainValidationException(ConsentErrorCodes.INVALID_CONSENT, "consent must cover at least one data scope");
        }
        if (consent.actions().isEmpty()) {
            throw new DomainValidationException(ConsentErrorCodes.INVALID_CONSENT, "consent must grant at least one action");
        }
        if (consent.validUntil() != null && consent.validUntil().isBefore(consent.grantedAt())) {
            throw new DomainValidationException(ConsentErrorCodes.INVALID_CONSENT, "validUntil cannot be in the past");
        }
    }
}
