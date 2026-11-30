package com.medimitra.consentaccess.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.DomainValidationException;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PatientOwnershipClient;
import com.medimitra.consentaccess.application.port.ConsentPolicy;
import com.medimitra.consentaccess.application.port.ConsentRepository;
import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.ConsentStatus;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConsentServiceTest {

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    private ConsentService service(
            ConsentRepository repository, PatientOwnershipClient patientOwnershipClient, ConsentPolicy policy, EventPublisher eventPublisher) {
        return new ConsentService(repository, patientOwnershipClient, policy, eventPublisher, clockProvider, new RandomIdGenerator());
    }

    @Test
    void grantSavesAndPublishesWhenCallerOwnsThePatient() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        UUID granteeId = UUID.randomUUID();
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(ownerUserId));
        ConsentRepository repository = mock(ConsentRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        ConsentService service = service(repository, patientOwnershipClient, mock(ConsentPolicy.class), eventPublisher);

        Consent consent = service.grant(
                patientId, ownerUserId, Region.IN, granteeId, GranteeType.CAREGIVER, Set.of(DataScope.RECORDS), Set.of(ConsentAction.READ),
                "family caregiving", null);

        assertEquals(ConsentStatus.ACTIVE, consent.status());
        assertEquals(patientId, consent.patientId());
        verify(repository).save(consent);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void rejectsGrantWhenCallerIsNotTheOwner() {
        UUID patientId = UUID.randomUUID();
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(UUID.randomUUID()));
        ConsentService service = service(mock(ConsentRepository.class), patientOwnershipClient, mock(ConsentPolicy.class), mock(EventPublisher.class));

        assertThrows(
                ConsentRequiredException.class,
                () -> service.grant(
                        patientId, UUID.randomUUID(), Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                        Set.of(ConsentAction.READ), "purpose", null));
    }

    @Test
    void rejectsGrantForAnUnknownPatient() {
        UUID patientId = UUID.randomUUID();
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.empty());
        ConsentService service = service(mock(ConsentRepository.class), patientOwnershipClient, mock(ConsentPolicy.class), mock(EventPublisher.class));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.grant(
                        patientId, UUID.randomUUID(), Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                        Set.of(ConsentAction.READ), "purpose", null));
    }

    @Test
    void grantPropagatesAPolicyValidationFailureWithoutSavingOrPublishing() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(ownerUserId));
        ConsentPolicy policy = mock(ConsentPolicy.class);
        doThrow(new DomainValidationException(com.medimitra.consentaccess.ConsentErrorCodes.INVALID_CONSENT, "bad")).when(policy).validate(any());
        ConsentRepository repository = mock(ConsentRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        ConsentService service = service(repository, patientOwnershipClient, policy, eventPublisher);

        assertThrows(
                DomainValidationException.class,
                () -> service.grant(
                        patientId, ownerUserId, Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                        Set.of(ConsentAction.READ), "purpose", null));
        verify(repository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void listReturnsConsentsForTheOwner() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(ownerUserId));
        Consent consent = Consent.grant(
                UUID.randomUUID(), patientId, Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                Set.of(ConsentAction.READ), "purpose", null, clockProvider.now());
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findByPatientId(patientId)).thenReturn(List.of(consent));
        ConsentService service = service(repository, patientOwnershipClient, mock(ConsentPolicy.class), mock(EventPublisher.class));

        assertEquals(List.of(consent), service.list(patientId, ownerUserId));
    }

    @Test
    void rejectsListFromANonOwner() {
        UUID patientId = UUID.randomUUID();
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(UUID.randomUUID()));
        ConsentService service = service(mock(ConsentRepository.class), patientOwnershipClient, mock(ConsentPolicy.class), mock(EventPublisher.class));

        assertThrows(ConsentRequiredException.class, () -> service.list(patientId, UUID.randomUUID()));
    }

    @Test
    void revokeFlipsStatusAndPublishes() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        UUID consentId = UUID.randomUUID();
        Consent active = Consent.grant(
                consentId, patientId, Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                Set.of(ConsentAction.READ), "purpose", null, clockProvider.now());
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findById(consentId)).thenReturn(Optional.of(active));
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(ownerUserId));
        EventPublisher eventPublisher = mock(EventPublisher.class);
        ConsentService service = service(repository, patientOwnershipClient, mock(ConsentPolicy.class), eventPublisher);

        Consent revoked = service.revoke(consentId, ownerUserId, "no longer needed");

        assertEquals(ConsentStatus.REVOKED, revoked.status());
        verify(repository).save(revoked);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void rejectsRevokeOfAnAlreadyRevokedConsent() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        UUID consentId = UUID.randomUUID();
        Consent revokedAlready = Consent
                .grant(
                        consentId, patientId, Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                        Set.of(ConsentAction.READ), "purpose", null, clockProvider.now())
                .revoke(clockProvider.now());
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findById(consentId)).thenReturn(Optional.of(revokedAlready));
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(ownerUserId));
        ConsentService service = service(repository, patientOwnershipClient, mock(ConsentPolicy.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.revoke(consentId, ownerUserId, "reason"));
    }

    @Test
    void rejectsRevokeFromANonOwner() {
        UUID patientId = UUID.randomUUID();
        UUID consentId = UUID.randomUUID();
        Consent active = Consent.grant(
                consentId, patientId, Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                Set.of(ConsentAction.READ), "purpose", null, clockProvider.now());
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findById(consentId)).thenReturn(Optional.of(active));
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        when(patientOwnershipClient.findOwnerUserId(patientId)).thenReturn(Optional.of(UUID.randomUUID()));
        ConsentService service = service(repository, patientOwnershipClient, mock(ConsentPolicy.class), mock(EventPublisher.class));

        assertThrows(ConsentRequiredException.class, () -> service.revoke(consentId, UUID.randomUUID(), "reason"));
    }

    @Test
    void autoGrantSavesAndPublishesWithoutAnOwnershipCheck() {
        UUID patientId = UUID.randomUUID();
        UUID granteeId = UUID.randomUUID();
        PatientOwnershipClient patientOwnershipClient = mock(PatientOwnershipClient.class);
        ConsentRepository repository = mock(ConsentRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        ConsentService service = service(repository, patientOwnershipClient, mock(ConsentPolicy.class), eventPublisher);

        Consent consent = service.autoGrant(
                patientId, Region.IN, granteeId, GranteeType.CAREGIVER, Set.of(DataScope.RECORDS), Set.of(ConsentAction.READ),
                "family caregiving", null);

        assertEquals(ConsentStatus.ACTIVE, consent.status());
        assertEquals(patientId, consent.patientId());
        verify(repository).save(consent);
        verify(eventPublisher).publish(any(EventEnvelope.class));
        verify(patientOwnershipClient, never()).findOwnerUserId(any());
    }

    @Test
    void rejectsRevokeOfAnUnknownConsent() {
        ConsentRepository repository = mock(ConsentRepository.class);
        when(repository.findById(any())).thenReturn(Optional.empty());
        ConsentService service =
                service(repository, mock(PatientOwnershipClient.class), mock(ConsentPolicy.class), mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.revoke(UUID.randomUUID(), UUID.randomUUID(), "reason"));
    }
}
