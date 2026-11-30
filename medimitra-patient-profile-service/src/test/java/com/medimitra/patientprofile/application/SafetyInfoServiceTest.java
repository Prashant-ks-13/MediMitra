package com.medimitra.patientprofile.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.patientprofile.application.port.PatientRepository;
import com.medimitra.patientprofile.application.port.SafetyInfoRepository;
import com.medimitra.patientprofile.domain.Allergy;
import com.medimitra.patientprofile.domain.AllergySeverity;
import com.medimitra.patientprofile.domain.EmergencyContact;
import com.medimitra.patientprofile.domain.Patient;
import com.medimitra.patientprofile.domain.SafetyInfo;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SafetyInfoServiceTest {

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    @Test
    void getReturnsAnEmptyDefaultWhenNothingWasEverSaved() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId)).thenReturn(Optional.of(Patient.newlyRegistered(patientId, ownerUserId, Region.IN, clockProvider.now())));
        SafetyInfoRepository repository = mock(SafetyInfoRepository.class);
        when(repository.findByPatientId(patientId)).thenReturn(Optional.empty());
        SafetyInfoService service = new SafetyInfoService(repository, patientRepository, clockProvider);

        SafetyInfo info = service.get(patientId, ownerUserId);

        assertEquals(patientId, info.patientId());
        assertTrue(info.allergies().isEmpty());
    }

    @Test
    void rejectsGetFromANonOwner() {
        UUID patientId = UUID.randomUUID();
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId))
                .thenReturn(Optional.of(Patient.newlyRegistered(patientId, UUID.randomUUID(), Region.IN, clockProvider.now())));
        SafetyInfoService service = new SafetyInfoService(mock(SafetyInfoRepository.class), patientRepository, clockProvider);

        assertThrows(ConsentRequiredException.class, () -> service.get(patientId, UUID.randomUUID()));
    }

    @Test
    void rejectsGetForAnUnknownPatient() {
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(org.mockito.ArgumentMatchers.any())).thenReturn(Optional.empty());
        SafetyInfoService service = new SafetyInfoService(mock(SafetyInfoRepository.class), patientRepository, clockProvider);

        assertThrows(ResourceNotFoundException.class, () -> service.get(UUID.randomUUID(), UUID.randomUUID()));
    }

    @Test
    void updateSavesAndReturnsTheReplacedLists() {
        UUID patientId = UUID.randomUUID();
        UUID ownerUserId = UUID.randomUUID();
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId)).thenReturn(Optional.of(Patient.newlyRegistered(patientId, ownerUserId, Region.IN, clockProvider.now())));
        SafetyInfoRepository repository = mock(SafetyInfoRepository.class);
        SafetyInfoService service = new SafetyInfoService(repository, patientRepository, clockProvider);
        List<Allergy> allergies = List.of(new Allergy("Peanuts", AllergySeverity.MODERATE, "Hives"));
        List<EmergencyContact> contacts = List.of(new EmergencyContact("Raj Rao", Relationship.SIBLING, "+91-9000000001"));

        SafetyInfo updated = service.update(patientId, ownerUserId, allergies, contacts);

        assertEquals(allergies, updated.allergies());
        assertEquals(contacts, updated.emergencyContacts());
        assertEquals(clockProvider.now(), updated.updatedAt());
        verify(repository).save(updated);
    }

    @Test
    void rejectsUpdateFromANonOwner() {
        UUID patientId = UUID.randomUUID();
        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.findById(patientId))
                .thenReturn(Optional.of(Patient.newlyRegistered(patientId, UUID.randomUUID(), Region.IN, clockProvider.now())));
        SafetyInfoService service = new SafetyInfoService(mock(SafetyInfoRepository.class), patientRepository, clockProvider);

        assertThrows(
                ConsentRequiredException.class, () -> service.update(patientId, UUID.randomUUID(), List.of(), List.of()));
    }
}
