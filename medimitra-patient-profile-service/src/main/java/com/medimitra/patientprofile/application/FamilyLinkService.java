package com.medimitra.patientprofile.application;

import com.medimitra.common.contracts.event.FamilyLinkAcceptedV1;
import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.UserId;
import com.medimitra.common.core.exception.AuthenticationFailedException;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.UserDirectoryClient;
import com.medimitra.patientprofile.PatientErrorCodes;
import com.medimitra.patientprofile.application.port.ConsentPort;
import com.medimitra.patientprofile.application.port.FamilyInvitationSender;
import com.medimitra.patientprofile.application.port.FamilyLinkRepository;
import com.medimitra.patientprofile.application.port.PatientRepository;
import com.medimitra.patientprofile.domain.FamilyLink;
import com.medimitra.patientprofile.domain.Patient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code /patients/{id}/family} (invite/list/remove, owner-only) and the top-level
 * {@code /family-links/accept} (caregiver, token-only — the LLD's {@code accept(InvitationToken)}
 * signature deliberately doesn't take a patient id, since the link is a one-time URL, not a
 * patient-scoped call).
 */
public class FamilyLinkService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final FamilyLinkRepository repository;
    private final PatientRepository patientRepository;
    private final UserDirectoryClient userDirectoryClient;
    private final FamilyInvitationSender invitationSender;
    private final ConsentPort consentPort;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;
    private final Duration invitationTtl;

    public FamilyLinkService(
            FamilyLinkRepository repository,
            PatientRepository patientRepository,
            UserDirectoryClient userDirectoryClient,
            FamilyInvitationSender invitationSender,
            ConsentPort consentPort,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            Duration invitationTtl) {
        this.repository = repository;
        this.patientRepository = patientRepository;
        this.userDirectoryClient = userDirectoryClient;
        this.invitationSender = invitationSender;
        this.consentPort = consentPort;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
        this.invitationTtl = invitationTtl;
    }

    @Transactional
    public FamilyLink invite(UUID patientId, UUID ownerUserId, String contactEmail, Relationship relationship) {
        Patient patient = findPatient(patientId);
        requireOwner(patient, ownerUserId);
        userDirectoryClient
                .findByEmail(contactEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PatientErrorCodes.CAREGIVER_ACCOUNT_NOT_FOUND, "no account for " + contactEmail));

        Instant now = clockProvider.now();
        String rawToken = generateToken();
        FamilyLink link = FamilyLink.invited(
                idGenerator.newId(), patientId, contactEmail, relationship, hash(rawToken), now.plus(invitationTtl), now);
        repository.save(link);
        invitationSender.send(contactEmail, rawToken);
        return link;
    }

    @Transactional
    public FamilyLink accept(String rawToken, UUID acceptingUserId) {
        FamilyLink link = repository
                .findByInvitationTokenHash(hash(rawToken))
                .orElseThrow(() -> new AuthenticationFailedException(
                        PatientErrorCodes.INVITATION_INVALID_OR_EXPIRED, "invitation token invalid or expired"));
        Instant now = clockProvider.now();
        if (!link.isPending() || link.invitationExpired(now)) {
            throw new AuthenticationFailedException(PatientErrorCodes.INVITATION_INVALID_OR_EXPIRED, "invitation token invalid or expired");
        }

        FamilyLink accepted = link.accept(acceptingUserId, now);
        repository.save(accepted);
        consentPort.recordCaregiverAccess(accepted.patientId(), acceptingUserId, accepted.relationship());
        eventPublisher.publish(EventEnvelope.<FamilyLinkAcceptedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("accepted")
                .aggregateType("family-link")
                .aggregateId(accepted.id().toString())
                .region(findPatient(accepted.patientId()).region())
                .occurredAt(now)
                .producer("patient-profile")
                .payload(new FamilyLinkAcceptedV1(accepted.patientId(), UserId.of(acceptingUserId), accepted.relationship(), now))
                .build());
        return accepted;
    }

    @Transactional
    public FamilyLink remove(UUID patientId, UUID ownerUserId, UUID linkId) {
        Patient patient = findPatient(patientId);
        requireOwner(patient, ownerUserId);
        FamilyLink link = findLink(patientId, linkId);
        FamilyLink removed = link.remove(clockProvider.now());
        repository.save(removed);
        return removed;
    }

    public List<FamilyLink> list(UUID patientId, UUID ownerUserId) {
        Patient patient = findPatient(patientId);
        requireOwner(patient, ownerUserId);
        return repository.findByPatientId(patientId);
    }

    private Patient findPatient(UUID patientId) {
        return patientRepository
                .findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException(PatientErrorCodes.PATIENT_NOT_FOUND, "no patient " + patientId));
    }

    private FamilyLink findLink(UUID patientId, UUID linkId) {
        FamilyLink link = repository
                .findById(linkId)
                .orElseThrow(() -> new ResourceNotFoundException(PatientErrorCodes.FAMILY_LINK_NOT_FOUND, "no family link " + linkId));
        if (!link.patientId().equals(patientId)) {
            throw new ResourceNotFoundException(PatientErrorCodes.FAMILY_LINK_NOT_FOUND, "no family link " + linkId);
        }
        return link;
    }

    private static void requireOwner(Patient patient, UUID requestingUserId) {
        if (!patient.isOwnedBy(requestingUserId)) {
            throw new ConsentRequiredException(PatientErrorCodes.CONSENT_REQUIRED, "no consent to manage family links for " + patient.id());
        }
    }

    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
