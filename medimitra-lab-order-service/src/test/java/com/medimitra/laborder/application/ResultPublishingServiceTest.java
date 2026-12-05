package com.medimitra.laborder.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.laborder.application.port.LabOrderRepository;
import com.medimitra.laborder.application.port.LabSigningKeyClient;
import com.medimitra.laborder.application.port.ResultPayload;
import com.medimitra.laborder.application.port.ResultPayloadLine;
import com.medimitra.laborder.application.port.ResultSignatureVerifier;
import com.medimitra.laborder.application.port.SignedResultPayload;
import com.medimitra.laborder.domain.LabOrder;
import com.medimitra.laborder.domain.LabOrderStatus;
import com.medimitra.laborder.domain.ResultFlag;
import com.medimitra.laborder.domain.ResultLine;
import com.medimitra.laborder.infrastructure.crypto.RsaEcResultSignatureVerifier;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plain unit test of the business logic — {@code @PreAuthorize} is Spring AOP and never fires on a directly-{@code new}-ed instance. */
class ResultPublishingServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");
    private static final String SIGNING_KEY_BASE64;
    private static final SignedResultPayload VALID_SIGNED_PAYLOAD;

    static {
        try {
            KeyPair keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
            SIGNING_KEY_BASE64 = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
            String payloadJson = "{\"lines\":[{\"testCode\":\"CBC\",\"value\":13.5,\"unit\":\"g/dL\",\"referenceRange\":\"12.0-15.5\",\"flag\":\"NORMAL\"}]}";
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(keyPair.getPrivate());
            signature.update(payloadJson.getBytes(StandardCharsets.UTF_8));
            VALID_SIGNED_PAYLOAD = new SignedResultPayload(payloadJson, Base64.getEncoder().encodeToString(signature.sign()));
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private ResultPublishingService service(LabOrderRepository repository, LabSigningKeyClient signingKeyClient, EventPublisher eventPublisher) {
        return service(repository, signingKeyClient, realVerifier(), eventPublisher);
    }

    private ResultPublishingService service(
            LabOrderRepository repository, LabSigningKeyClient signingKeyClient, ResultSignatureVerifier verifier, EventPublisher eventPublisher) {
        return new ResultPublishingService(repository, signingKeyClient, verifier, eventPublisher, clockProvider, new RandomIdGenerator());
    }

    private static ResultSignatureVerifier realVerifier() {
        return new RsaEcResultSignatureVerifier();
    }

    private LabOrder processingLabOrder(UUID id, UUID labId) {
        return LabOrder
                .book(id, UUID.randomUUID(), UUID.randomUUID(), labId, List.of(), "HOME", null, new Money(5000, "INR"), null, Region.IN, NOW)
                .markPaid(NOW)
                .scheduleCollection(NOW, NOW)
                .collect("BC-1", NOW)
                .startProcessing(NOW);
    }

    @Test
    void publishVerifiesTheSignatureAndMovesToResultsPublished() {
        UUID id = UUID.randomUUID();
        UUID labId = UUID.randomUUID();
        LabOrder processing = processingLabOrder(id, labId);
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(processing));
        LabSigningKeyClient signingKeyClient = mock(LabSigningKeyClient.class);
        when(signingKeyClient.findResultSigningKey(labId)).thenReturn(Optional.of(SIGNING_KEY_BASE64));
        EventPublisher eventPublisher = mock(EventPublisher.class);
        ResultPublishingService service = service(repository, signingKeyClient, eventPublisher);

        LabOrder published = service.publish(id, VALID_SIGNED_PAYLOAD);

        assertEquals(LabOrderStatus.RESULTS_PUBLISHED, published.status());
        assertEquals(1, published.results().size());
        assertEquals("CBC", published.results().get(0).testCode());
    }

    @Test
    void publishRejectsWhenNotProcessing() {
        UUID id = UUID.randomUUID();
        LabOrder booked = LabOrder.book(
                id, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), List.of(), "HOME", null, new Money(5000, "INR"), null, Region.IN,
                NOW);
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(booked));
        ResultPublishingService service = service(repository, mock(LabSigningKeyClient.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.publish(id, VALID_SIGNED_PAYLOAD));
    }

    @Test
    void publishRejectsWhenTheLabHasNoSigningKeyConfigured() {
        UUID id = UUID.randomUUID();
        UUID labId = UUID.randomUUID();
        LabOrder processing = processingLabOrder(id, labId);
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(processing));
        LabSigningKeyClient signingKeyClient = mock(LabSigningKeyClient.class);
        when(signingKeyClient.findResultSigningKey(labId)).thenReturn(Optional.empty());
        ResultPublishingService service = service(repository, signingKeyClient, mock(EventPublisher.class));

        assertThrows(ConflictException.class, () -> service.publish(id, VALID_SIGNED_PAYLOAD));
    }

    @Test
    void getNoSuchLabOrderRejects() {
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(any())).thenReturn(Optional.empty());
        ResultPublishingService service = service(repository, mock(LabSigningKeyClient.class), mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.publish(UUID.randomUUID(), VALID_SIGNED_PAYLOAD));
    }

    @Test
    void amendReusesTheExistingObservationIdForTheSameTestCode() {
        UUID id = UUID.randomUUID();
        UUID labId = UUID.randomUUID();
        UUID originalObservationId = UUID.randomUUID();
        LabOrder published = processingLabOrder(id, labId)
                .publishResults(
                        List.of(new ResultLine(originalObservationId, "CBC", 13.5, "g/dL", "12.0-15.5", ResultFlag.NORMAL)), NOW);
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(published));
        ResultSignatureVerifier verifier = mock(ResultSignatureVerifier.class);
        when(verifier.verify(any(), any()))
                .thenReturn(new ResultPayload(List.of(new ResultPayloadLine("CBC", 11.0, "g/dL", "12.0-15.5", ResultFlag.LOW))));
        LabSigningKeyClient signingKeyClient = mock(LabSigningKeyClient.class);
        when(signingKeyClient.findResultSigningKey(labId)).thenReturn(Optional.of(SIGNING_KEY_BASE64));
        EventPublisher eventPublisher = mock(EventPublisher.class);
        ResultPublishingService service = service(repository, signingKeyClient, verifier, eventPublisher);

        LabOrder amended = service.amend(id, VALID_SIGNED_PAYLOAD, "transcription error");

        assertEquals(LabOrderStatus.AMENDED, amended.status());
        assertEquals(originalObservationId, amended.results().get(0).observationId());
        assertEquals(11.0, amended.results().get(0).value());
        assertEquals("transcription error", amended.lastAmendmentReason());
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void amendRejectsWhenNoResultsHaveEverBeenPublished() {
        UUID id = UUID.randomUUID();
        LabOrder processing = processingLabOrder(id, UUID.randomUUID());
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(processing));
        ResultPublishingService service = service(repository, mock(LabSigningKeyClient.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.amend(id, VALID_SIGNED_PAYLOAD, "oops"));
    }
}
