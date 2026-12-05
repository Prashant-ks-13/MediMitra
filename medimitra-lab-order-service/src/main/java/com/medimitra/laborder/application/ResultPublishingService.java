package com.medimitra.laborder.application;

import com.medimitra.common.contracts.event.LabResultPublishedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.InvalidSignatureException;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.laborder.LabOrderErrorCodes;
import com.medimitra.laborder.application.port.LabOrderRepository;
import com.medimitra.laborder.application.port.LabSigningKeyClient;
import com.medimitra.laborder.application.port.ResultPayload;
import com.medimitra.laborder.application.port.ResultPayloadLine;
import com.medimitra.laborder.application.port.ResultSignatureVerifier;
import com.medimitra.laborder.application.port.SignedResultPayload;
import com.medimitra.laborder.domain.LabOrder;
import com.medimitra.laborder.domain.ResultLine;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

/**
 * README section 11.10's {@code ResultPublishingService}, backing {@code .../results} and
 * {@code .../results/amend}. Every signed payload is verified against the lab's own
 * {@code resultSigningKey} (fetched fresh from Provider Directory, never cached here) before any
 * of its content is trusted — section 3.1 zero trust, same reasoning as {@code BookingService}'s
 * synchronous payment-capture check.
 */
public class ResultPublishingService {

    private final LabOrderRepository repository;
    private final LabSigningKeyClient signingKeyClient;
    private final ResultSignatureVerifier verifier;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public ResultPublishingService(
            LabOrderRepository repository,
            LabSigningKeyClient signingKeyClient,
            ResultSignatureVerifier verifier,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator) {
        this.repository = repository;
        this.signingKeyClient = signingKeyClient;
        this.verifier = verifier;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    /** README section 12.3: {@code PROCESSING --> RESULTS_PUBLISHED}. Mints a fresh {@code observationId} per result line. */
    @PreAuthorize("hasRole('LAB_STAFF')")
    @Transactional
    public LabOrder publish(UUID labOrderId, SignedResultPayload signedPayload) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.isProcessing()) {
            throw new InvalidStateTransitionException(LabOrderErrorCodes.NOT_PROCESSING, "lab order " + labOrderId + " is not processing");
        }
        ResultPayload payload = verifyPayload(labOrder, signedPayload);
        List<ResultLine> results = payload
                .lines()
                .stream()
                .map(line -> toResultLine(line, idGenerator.newId()))
                .toList();

        Instant now = clockProvider.now();
        LabOrder published = labOrder.publishResults(results, now);
        repository.save(published);
        publishEvent(published, now);
        return published;
    }

    /**
     * README section 12.3: {@code RESULTS_PUBLISHED|AMENDED --> AMENDED}. A corrected line reuses
     * the {@code observationId} already minted for the same {@code testCode} (same observation,
     * corrected value); a test code not previously published mints a new one.
     */
    @PreAuthorize("hasRole('LAB_STAFF')")
    @Transactional
    public LabOrder amend(UUID labOrderId, SignedResultPayload signedPayload, String reason) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.canAmend()) {
            throw new InvalidStateTransitionException(LabOrderErrorCodes.CANNOT_AMEND, "lab order " + labOrderId + " has no published results to amend");
        }
        ResultPayload payload = verifyPayload(labOrder, signedPayload);
        Map<String, UUID> existingObservationIdsByTestCode =
                labOrder.results().stream().collect(Collectors.toMap(ResultLine::testCode, ResultLine::observationId, (a, b) -> a));
        List<ResultLine> corrected = payload
                .lines()
                .stream()
                .map(line -> toResultLine(line, existingObservationIdsByTestCode.getOrDefault(line.testCode(), idGenerator.newId())))
                .toList();

        Instant now = clockProvider.now();
        LabOrder amended = labOrder.amendResults(corrected, reason, now);
        repository.save(amended);
        publishEvent(amended, now);
        return amended;
    }

    private ResultPayload verifyPayload(LabOrder labOrder, SignedResultPayload signedPayload) {
        String signingKeyBase64 = signingKeyClient
                .findResultSigningKey(labOrder.labId())
                .orElseThrow(() -> new ConflictException(LabOrderErrorCodes.NO_SIGNING_KEY, "lab " + labOrder.labId() + " has no resultSigningKey configured"));
        PublicKey publicKey = decodePublicKey(signingKeyBase64);
        return verifier.verify(signedPayload, publicKey);
    }

    private static PublicKey decodePublicKey(String signingKeyBase64) {
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(signingKeyBase64);
        } catch (IllegalArgumentException e) {
            throw new InvalidSignatureException(LabOrderErrorCodes.INVALID_RESULT_SIGNATURE, "lab's resultSigningKey is not valid base64");
        }
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        for (String algorithm : List.of("RSA", "EC")) {
            try {
                return KeyFactory.getInstance(algorithm).generatePublic(spec);
            } catch (InvalidKeySpecException | NoSuchAlgorithmException ignored) {
                // try the next supported algorithm
            }
        }
        throw new InvalidSignatureException(LabOrderErrorCodes.INVALID_RESULT_SIGNATURE, "lab's resultSigningKey is neither a valid RSA nor EC public key");
    }

    private static ResultLine toResultLine(ResultPayloadLine line, UUID observationId) {
        return new ResultLine(observationId, line.testCode(), line.value(), line.unit(), line.referenceRange(), line.flag());
    }

    private void publishEvent(LabOrder labOrder, Instant now) {
        List<UUID> observationIds = labOrder.results().stream().map(ResultLine::observationId).toList();
        eventPublisher.publish(EventEnvelope.<LabResultPublishedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("published")
                .aggregateType("lab_result")
                .aggregateId(labOrder.id().toString())
                .region(labOrder.region())
                .occurredAt(now)
                .producer("lab-order")
                .payload(new LabResultPublishedV1(labOrder.id(), labOrder.patientId(), observationIds, now))
                .build());
    }

    private LabOrder find(UUID labOrderId) {
        return repository
                .findById(labOrderId)
                .orElseThrow(() -> new ResourceNotFoundException(LabOrderErrorCodes.LAB_ORDER_NOT_FOUND, "no lab order " + labOrderId));
    }
}
