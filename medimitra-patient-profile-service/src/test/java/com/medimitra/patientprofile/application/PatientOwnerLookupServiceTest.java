package com.medimitra.patientprofile.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.patientprofile.application.port.PatientRepository;
import com.medimitra.patientprofile.domain.Patient;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PatientOwnerLookupServiceTest {

    @Test
    void returnsTheOwningUserIdForAKnownPatient() {
        PatientRepository repository = mock(PatientRepository.class);
        UUID patientId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(repository.findById(patientId)).thenReturn(Optional.of(Patient.newlyRegistered(patientId, userId, Region.IN, Instant.now())));
        PatientOwnerLookupService service = new PatientOwnerLookupService(repository);

        assertEquals(userId, service.findOwnerUserId(patientId));
    }

    @Test
    void rejectsAnUnknownPatientId() {
        PatientRepository repository = mock(PatientRepository.class);
        when(repository.findById(org.mockito.ArgumentMatchers.any())).thenReturn(Optional.empty());
        PatientOwnerLookupService service = new PatientOwnerLookupService(repository);

        assertThrows(ResourceNotFoundException.class, () -> service.findOwnerUserId(UUID.randomUUID()));
    }
}
