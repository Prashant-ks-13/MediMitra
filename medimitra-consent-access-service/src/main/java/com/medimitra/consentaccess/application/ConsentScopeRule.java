package com.medimitra.consentaccess.application;

import com.medimitra.consentaccess.domain.AccessDecision;
import com.medimitra.consentaccess.domain.AccessRequest;
import com.medimitra.consentaccess.domain.Consent;
import java.util.List;
import java.util.Optional;

/**
 * Allows when some consent for this patient is active and covers the requested action. Despite
 * the name (kept to match the README LLD's rule chain), this does NOT yet filter by {@code DataScope}
 * — no caller of {@code /access/check} passes a scope today (see {@code Consent}'s {@code scopes}
 * field Javadoc), so "scope" here means "the grantee has any covering consent at all."
 */
public final class ConsentScopeRule implements AccessRule {

    @Override
    public Optional<AccessDecision> evaluate(AccessRequest request, List<Consent> consents) {
        boolean covered = consents.stream().anyMatch(consent -> consent.covers(request.action(), request.now()));
        return covered ? Optional.of(AccessDecision.allow("an active consent covers " + request.action())) : Optional.empty();
    }
}
