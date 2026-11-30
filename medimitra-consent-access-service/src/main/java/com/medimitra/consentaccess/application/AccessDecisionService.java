package com.medimitra.consentaccess.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.consentaccess.application.port.ConsentRepository;
import com.medimitra.consentaccess.domain.AccessDecision;
import com.medimitra.consentaccess.domain.AccessRequest;
import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Backs {@code GET /access/check} — the policy decision point every other service defers to
 * (README section 3.1 zero trust). Rules run in a fixed order (self-access first, so a patient's
 * own calls never depend on a consent record existing); the first rule to return an opinion wins.
 * No rule firing is a deny — fail closed, not fail open. {@code BreakGlassRule} (emergency
 * override) is deferred: it needs its own audit trail and notification flow that don't exist yet.
 */
public class AccessDecisionService {

    private final ConsentRepository repository;
    private final List<AccessRule> rules;
    private final ClockProvider clockProvider;

    public AccessDecisionService(ConsentRepository repository, List<AccessRule> rules, ClockProvider clockProvider) {
        this.repository = repository;
        this.rules = rules;
        this.clockProvider = clockProvider;
    }

    public AccessDecision decide(UUID actorId, UUID patientId, ConsentAction action) {
        List<Consent> consents = repository.findByPatientId(patientId);
        AccessRequest request = new AccessRequest(actorId, patientId, action, clockProvider.now());
        for (AccessRule rule : rules) {
            Optional<AccessDecision> decision = rule.evaluate(request, consents);
            if (decision.isPresent()) {
                return decision.get();
            }
        }
        return AccessDecision.deny("no rule granted access");
    }
}
