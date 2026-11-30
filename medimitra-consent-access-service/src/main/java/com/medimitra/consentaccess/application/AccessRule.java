package com.medimitra.consentaccess.application;

import com.medimitra.consentaccess.domain.AccessDecision;
import com.medimitra.consentaccess.domain.AccessRequest;
import com.medimitra.consentaccess.domain.Consent;
import java.util.List;
import java.util.Optional;

/**
 * A pure business-logic strategy, not a hexagonal port — nothing external implements this, it's
 * an extension point within the application layer itself (README section 11.5's rule chain:
 * {@code SelfAccessRule}, {@code ConsentScopeRule}, and a future {@code BreakGlassRule}, deferred
 * for v1 — see {@link AccessDecisionService}'s Javadoc).
 *
 * <p>Returns empty when this rule has no opinion, letting the chain fall through; returns a
 * decision when it has a definitive answer.
 */
public interface AccessRule {
    Optional<AccessDecision> evaluate(AccessRequest request, List<Consent> consents);
}
