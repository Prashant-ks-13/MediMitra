package com.medimitra.patientprofile.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.AuthenticationFailedException;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.UserDirectoryClient;
import com.medimitra.patientprofile.application.port.ConsentPort;
import com.medimitra.patientprofile.application.port.FamilyInvitationSender;
import com.medimitra.patientprofile.application.port.FamilyLinkRepository;
import com.medimitra.patientprofile.application.port.PatientRepository;
import com.medimitra.patientprofile.domain.FamilyLink;
import com.medimitra.patientprofile.domain.FamilyLinkStatus;
import com.medimitra.patientprofile.domain.Patient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FamilyLinkServiceTest {

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    private FamilyLinkService service(
            FamilyLinkRepository repository, PatientRepository patientRepository, UserDirectoryClient userDirectoryClient,
            FamilyInvitationSender invitationSender, ConsentPort consentPort, EventPublisher eventPublisher) {
        return new FamilyLinkService(
                repository, patientRepository, userDirectoryClient, invitationSender, consentPort, eventPublisher, clockProvider,
                new RandomIdGenerator(), Duration.ofDays(7));
    }

    @Test
    void ownerCanInviteAnExistingAccountAndTheRawTokenHashesToWhatIsSaved() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        Patient patient = Patient.newlyRegistered(patientId, ownerUserId, Region.IN, clockProvider.now());
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId)).thenReturn(Optional.of(patient));
        UserDirectoryClient userDirectoryClient = mock(UserDirectoryClient.class);
        when(userDirectoryClient.findByEmail("caregiver@b.com"))
                .thenReturn(Optional.of(new UserDirectoryClient.Found(UUID.randomUUID(), com.medimitra.common.contracts.event.UserRole.CAREGIVER)));
        FamilyInvitationSender invitationSender = mock(FamilyInvitationSender.class);
        FamilyLinkRepository repository = mock(FamilyLinkRepository.class);
        FamilyLinkService service =
                service(repository, patientRepository, userDirectoryClient, invitationSender, mock(ConsentPort.class), mock(EventPublisher.class));

        FamilyLink link = service.invite(patientId, ownerUserId, "caregiver@b.com", Relationship.CHILD);

        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(invitationSender).send(eq("caregiver@b.com"), tokenCaptor.capture());
        assertEquals(sha256(tokenCaptor.getValue()), link.invitationTokenHash());
        assertEquals(FamilyLinkStatus.PENDING, link.status());
        verify(repository).save(link);
    }

    @Test
    void rejectsInviteWhenNoAccountExistsForTheContactEmail() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId)).thenReturn(Optional.of(Patient.newlyRegistered(patientId, ownerUserId, Region.IN, clockProvider.now())));
        UserDirectoryClient userDirectoryClient = mock(UserDirectoryClient.class);
        when(userDirectoryClient.findByEmail("unknown@b.com")).thenReturn(Optional.empty());
        FamilyLinkService service = service(
                mock(FamilyLinkRepository.class), patientRepository, userDirectoryClient, mock(FamilyInvitationSender.class),
                mock(ConsentPort.class), mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.invite(patientId, ownerUserId, "unknown@b.com", Relationship.CHILD));
    }

    @Test
    void rejectsInviteFromANonOwner() {
        UUID patientId = UUID.randomUUID();
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId))
                .thenReturn(Optional.of(Patient.newlyRegistered(patientId, UUID.randomUUID(), Region.IN, clockProvider.now())));
        FamilyLinkService service = service(
                mock(FamilyLinkRepository.class), patientRepository, mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class),
                mock(ConsentPort.class), mock(EventPublisher.class));

        assertThrows(
                ConsentRequiredException.class, () -> service.invite(patientId, UUID.randomUUID(), "caregiver@b.com", Relationship.CHILD));
    }

    @Test
    void acceptResolvesByTokenRecordsTheCaregiverAndPublishesTheEvent() {
        UUID patientId = UUID.randomUUID();
        UUID caregiverUserId = UUID.randomUUID();
        FamilyLink pending = FamilyLink.invited(
                UUID.randomUUID(), patientId, "caregiver@b.com", Relationship.PARENT, sha256("raw-token"), clockProvider.now().plusSeconds(60),
                clockProvider.now());
        FamilyLinkRepository repository = mock(FamilyLinkRepository.class);
        when(repository.findByInvitationTokenHash(sha256("raw-token"))).thenReturn(Optional.of(pending));
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId))
                .thenReturn(Optional.of(Patient.newlyRegistered(patientId, UUID.randomUUID(), Region.IN, clockProvider.now())));
        ConsentPort consentPort = mock(ConsentPort.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        FamilyLinkService service =
                service(repository, patientRepository, mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class), consentPort, eventPublisher);

        FamilyLink accepted = service.accept("raw-token", caregiverUserId);

        assertEquals(FamilyLinkStatus.ACCEPTED, accepted.status());
        assertEquals(caregiverUserId, accepted.caregiverUserId());
        verify(repository).save(accepted);
        verify(consentPort).recordCaregiverAccess(patientId, caregiverUserId, Relationship.PARENT);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void rejectsAcceptWithAnUnknownToken() {
        FamilyLinkRepository repository = mock(FamilyLinkRepository.class);
        when(repository.findByInvitationTokenHash(anyString())).thenReturn(Optional.empty());
        FamilyLinkService service = service(
                repository, mock(PatientRepository.class), mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class),
                mock(ConsentPort.class), mock(EventPublisher.class));

        assertThrows(AuthenticationFailedException.class, () -> service.accept("bogus-token", UUID.randomUUID()));
    }

    @Test
    void rejectsAcceptWithAnExpiredToken() {
        FamilyLink expired = FamilyLink.invited(
                UUID.randomUUID(), UUID.randomUUID(), "caregiver@b.com", Relationship.CHILD, sha256("raw-token"),
                clockProvider.now().minusSeconds(1), clockProvider.now().minusSeconds(120));
        FamilyLinkRepository repository = mock(FamilyLinkRepository.class);
        when(repository.findByInvitationTokenHash(sha256("raw-token"))).thenReturn(Optional.of(expired));
        FamilyLinkService service = service(
                repository, mock(PatientRepository.class), mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class),
                mock(ConsentPort.class), mock(EventPublisher.class));

        assertThrows(AuthenticationFailedException.class, () -> service.accept("raw-token", UUID.randomUUID()));
    }

    @Test
    void rejectsAcceptOfAnAlreadyAcceptedLink() {
        FamilyLink alreadyAccepted = FamilyLink
                .invited(
                        UUID.randomUUID(), UUID.randomUUID(), "caregiver@b.com", Relationship.CHILD, sha256("raw-token"),
                        clockProvider.now().plusSeconds(60), clockProvider.now())
                .accept(UUID.randomUUID(), clockProvider.now());
        FamilyLinkRepository repository = mock(FamilyLinkRepository.class);
        when(repository.findByInvitationTokenHash(anyString())).thenReturn(Optional.of(alreadyAccepted));
        FamilyLinkService service = service(
                repository, mock(PatientRepository.class), mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class),
                mock(ConsentPort.class), mock(EventPublisher.class));

        assertThrows(AuthenticationFailedException.class, () -> service.accept("raw-token", UUID.randomUUID()));
    }

    @Test
    void ownerCanRemoveTheirOwnLink() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        UUID linkId = UUID.randomUUID();
        FamilyLink link =
                FamilyLink.invited(linkId, patientId, "caregiver@b.com", Relationship.CHILD, "hash", clockProvider.now().plusSeconds(60), clockProvider.now());
        FamilyLinkRepository repository = mock(FamilyLinkRepository.class);
        when(repository.findById(linkId)).thenReturn(Optional.of(link));
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId)).thenReturn(Optional.of(Patient.newlyRegistered(patientId, ownerUserId, Region.IN, clockProvider.now())));
        FamilyLinkService service = service(
                repository, patientRepository, mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class), mock(ConsentPort.class),
                mock(EventPublisher.class));

        FamilyLink removed = service.remove(patientId, ownerUserId, linkId);

        assertEquals(FamilyLinkStatus.REMOVED, removed.status());
        verify(repository).save(removed);
    }

    @Test
    void rejectsRemoveWhenTheLinkBelongsToADifferentPatient() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        UUID linkId = UUID.randomUUID();
        FamilyLink linkForAnotherPatient = FamilyLink.invited(
                linkId, UUID.randomUUID(), "caregiver@b.com", Relationship.CHILD, "hash", clockProvider.now().plusSeconds(60), clockProvider.now());
        FamilyLinkRepository repository = mock(FamilyLinkRepository.class);
        when(repository.findById(linkId)).thenReturn(Optional.of(linkForAnotherPatient));
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId)).thenReturn(Optional.of(Patient.newlyRegistered(patientId, ownerUserId, Region.IN, clockProvider.now())));
        FamilyLinkService service = service(
                repository, patientRepository, mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class), mock(ConsentPort.class),
                mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.remove(patientId, ownerUserId, linkId));
        verify(repository, never()).save(any());
    }

    @Test
    void ownerCanListTheirFamilyLinks() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        FamilyLink link =
                FamilyLink.invited(UUID.randomUUID(), patientId, "a@b.com", Relationship.CHILD, "hash", clockProvider.now().plusSeconds(60), clockProvider.now());
        FamilyLinkRepository repository = mock(FamilyLinkRepository.class);
        when(repository.findByPatientId(patientId)).thenReturn(List.of(link));
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId)).thenReturn(Optional.of(Patient.newlyRegistered(patientId, ownerUserId, Region.IN, clockProvider.now())));
        FamilyLinkService service = service(
                repository, patientRepository, mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class), mock(ConsentPort.class),
                mock(EventPublisher.class));

        assertEquals(List.of(link), service.list(patientId, ownerUserId));
    }

    @Test
    void rejectsListFromANonOwner() {
        UUID patientId = UUID.randomUUID();
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId))
                .thenReturn(Optional.of(Patient.newlyRegistered(patientId, UUID.randomUUID(), Region.IN, clockProvider.now())));
        FamilyLinkService service = service(
                mock(FamilyLinkRepository.class), patientRepository, mock(UserDirectoryClient.class), mock(FamilyInvitationSender.class),
                mock(ConsentPort.class), mock(EventPublisher.class));

        assertThrows(ConsentRequiredException.class, () -> service.list(patientId, UUID.randomUUID()));
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
