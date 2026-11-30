package com.medimitra.patientprofile.application;

import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.patientprofile.PatientErrorCodes;
import com.medimitra.patientprofile.application.port.PatientRepository;
import com.medimitra.patientprofile.domain.Patient;
import java.util.UUID;

/**
 * Backs {@code GET /patients/{id}/owner} — the one cross-service lookup other services use to
 * resolve a Patient Profile {@code patientId} to its owning {@code userId}, since the two ids are
 * never the same (see {@link Patient}'s Javadoc). Deliberately does NOT enforce ownership itself —
 * that would be circular, since resolving the owner is the whole point of the call.
 */
public class PatientOwnerLookupService {

    private final PatientRepository repository;

    public PatientOwnerLookupService(PatientRepository repository) {
        this.repository = repository;
    }

    public UUID findOwnerUserId(UUID patientId) {
        return repository
                .findById(patientId)
                .map(Patient::userId)
                .orElseThrow(() -> new ResourceNotFoundException(PatientErrorCodes.PATIENT_NOT_FOUND, "no patient " + patientId));
    }
}
