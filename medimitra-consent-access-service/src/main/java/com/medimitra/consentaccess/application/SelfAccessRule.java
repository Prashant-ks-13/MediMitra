package com.medimitra.consentaccess.application;

import com.medimitra.common.security.PatientOwnershipClient;
import com.medimitra.consentaccess.domain.AccessDecision;
import com.medimitra.consentaccess.domain.AccessRequest;
import com.medimitra.consentaccess.domain.Consent;
import java.util.List;
import java.util.Optional;

/** A patient may always act on their own data — no consent record needed, since consent is between a patient and someone else. */
public final class SelfAccessRule implements AccessRule {

    private final PatientOwnershipClient patientOwnershipClient;

    public SelfAccessRule(PatientOwnershipClient patientOwnershipClient) {
        this.patientOwnershipClient = patientOwnershipClient;
    }

    @Override
    public Optional<AccessDecision> evaluate(AccessRequest request, List<Consent> consents) {
        return patientOwnershipClient
                .findOwnerUserId(request.patientId())
                .filter(ownerUserId -> ownerUserId.equals(request.actorId()))
                .map(ownerUserId -> AccessDecision.allow("actor is the patient themselves"));
    }
}
