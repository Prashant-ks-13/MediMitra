package com.medimitra.consentaccess.application;

import com.medimitra.common.contracts.event.ConsentGrantedV1;
import com.medimitra.common.contracts.event.ConsentRevokedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PatientOwnershipClient;
import com.medimitra.consentaccess.ConsentErrorCodes;
import com.medimitra.consentaccess.application.port.ConsentPolicy;
import com.medimitra.consentaccess.application.port.ConsentRepository;
import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code POST /consents}, {@code GET /consents}, {@code POST /consents/{id}/revoke}. v1 is
 * patient-only: only the patient who owns {@code patientId} may grant/list/revoke their own
 * consents — ownership is resolved via {@link PatientOwnershipClient} since this service has no
 * local copy of Patient Profile's data.
 *
 * <p>{@link #autoGrant} is the other entry point: system-initiated grants from
 * {@code family-link.accepted}/{@code appointment.checked_in} consumers, where the event itself
 * (a mutually-accepted family link, a real visit check-in) already establishes legitimacy — there
 * is no "requesting user" to check ownership against, so it deliberately skips {@link #requireOwner}.
 */
public class ConsentService {

    private final ConsentRepository repository;
    private final PatientOwnershipClient patientOwnershipClient;
    private final ConsentPolicy policy;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public ConsentService(
            ConsentRepository repository,
            PatientOwnershipClient patientOwnershipClient,
            ConsentPolicy policy,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator) {
        this.repository = repository;
        this.patientOwnershipClient = patientOwnershipClient;
        this.policy = policy;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    @Transactional
    public Consent grant(
            UUID patientId,
            UUID requestingUserId,
            Region requestingUserRegion,
            UUID granteeId,
            GranteeType granteeType,
            Set<DataScope> scopes,
            Set<ConsentAction> actions,
            String purpose,
            Instant validUntil) {
        requireOwner(patientId, requestingUserId);
        return createAndSave(patientId, requestingUserRegion, granteeId, granteeType, scopes, actions, purpose, validUntil);
    }

    @Transactional
    public Consent autoGrant(
            UUID patientId,
            Region region,
            UUID granteeId,
            GranteeType granteeType,
            Set<DataScope> scopes,
            Set<ConsentAction> actions,
            String purpose,
            Instant validUntil) {
        return createAndSave(patientId, region, granteeId, granteeType, scopes, actions, purpose, validUntil);
    }

    private Consent createAndSave(
            UUID patientId,
            Region region,
            UUID granteeId,
            GranteeType granteeType,
            Set<DataScope> scopes,
            Set<ConsentAction> actions,
            String purpose,
            Instant validUntil) {
        Instant now = clockProvider.now();
        Consent consent = Consent.grant(idGenerator.newId(), patientId, region, granteeId, granteeType, scopes, actions, purpose, validUntil, now);
        policy.validate(consent);
        repository.save(consent);
        eventPublisher.publish(EventEnvelope.<ConsentGrantedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("granted")
                .aggregateType("consent")
                .aggregateId(consent.id().toString())
                .region(consent.region())
                .occurredAt(now)
                .producer("consent-access")
                .payload(new ConsentGrantedV1(
                        consent.id(), consent.patientId(), consent.granteeId(), consent.granteeType().name(),
                        consent.scopes().stream().map(Enum::name).toList(), consent.purpose(), consent.validUntil(), now))
                .build());
        return consent;
    }

    public List<Consent> list(UUID patientId, UUID requestingUserId) {
        requireOwner(patientId, requestingUserId);
        return repository.findByPatientId(patientId);
    }

    @Transactional
    public Consent revoke(UUID consentId, UUID requestingUserId, String reason) {
        Consent consent = findConsent(consentId);
        requireOwner(consent.patientId(), requestingUserId);
        if (consent.isRevoked()) {
            throw new InvalidStateTransitionException(ConsentErrorCodes.ALREADY_REVOKED, "consent " + consentId + " is already revoked");
        }
        Instant now = clockProvider.now();
        Consent revoked = consent.revoke(now);
        repository.save(revoked);
        eventPublisher.publish(EventEnvelope.<ConsentRevokedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("revoked")
                .aggregateType("consent")
                .aggregateId(consentId.toString())
                .region(revoked.region())
                .occurredAt(now)
                .producer("consent-access")
                .payload(new ConsentRevokedV1(consentId, revoked.patientId(), requestingUserId, reason, now))
                .build());
        return revoked;
    }

    private Consent findConsent(UUID consentId) {
        return repository
                .findById(consentId)
                .orElseThrow(() -> new ResourceNotFoundException(ConsentErrorCodes.CONSENT_NOT_FOUND, "no consent " + consentId));
    }

    private void requireOwner(UUID patientId, UUID requestingUserId) {
        UUID ownerUserId = patientOwnershipClient
                .findOwnerUserId(patientId)
                .orElseThrow(() -> new ResourceNotFoundException(ConsentErrorCodes.PATIENT_NOT_FOUND, "no patient " + patientId));
        if (!ownerUserId.equals(requestingUserId)) {
            throw new ConsentRequiredException(ConsentErrorCodes.OWNER_ONLY, "no consent to manage consents for patient " + patientId);
        }
    }
}
