package com.medimitra.patientprofile.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.patientprofile.PatientErrorCodes;
import com.medimitra.patientprofile.application.port.PatientRepository;
import com.medimitra.patientprofile.application.port.SafetyInfoRepository;
import com.medimitra.patientprofile.domain.Allergy;
import com.medimitra.patientprofile.domain.EmergencyContact;
import com.medimitra.patientprofile.domain.Patient;
import com.medimitra.patientprofile.domain.SafetyInfo;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code GET/PUT /patients/{id}/safety-info}; owner-only, same v1 scoping as
 * {@link PatientProfileService}. {@code PUT} replaces the whole allergy/emergency-contact list —
 * no per-item add/remove endpoints, matching how the LLD describes this as one profile section.
 */
public class SafetyInfoService {

    private final SafetyInfoRepository repository;
    private final PatientRepository patientRepository;
    private final ClockProvider clockProvider;

    public SafetyInfoService(SafetyInfoRepository repository, PatientRepository patientRepository, ClockProvider clockProvider) {
        this.repository = repository;
        this.patientRepository = patientRepository;
        this.clockProvider = clockProvider;
    }

    public SafetyInfo get(UUID patientId, UUID requestingUserId) {
        Patient patient = findPatient(patientId);
        requireOwner(patient, requestingUserId);
        return repository.findByPatientId(patientId).orElseGet(() -> SafetyInfo.empty(patientId));
    }

    @Transactional
    public SafetyInfo update(UUID patientId, UUID requestingUserId, List<Allergy> allergies, List<EmergencyContact> emergencyContacts) {
        Patient patient = findPatient(patientId);
        requireOwner(patient, requestingUserId);
        SafetyInfo updated = SafetyInfo.empty(patientId).withDetails(allergies, emergencyContacts, clockProvider.now());
        repository.save(updated);
        return updated;
    }

    private Patient findPatient(UUID patientId) {
        return patientRepository
                .findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException(PatientErrorCodes.PATIENT_NOT_FOUND, "no patient " + patientId));
    }

    private static void requireOwner(Patient patient, UUID requestingUserId) {
        if (!patient.isOwnedBy(requestingUserId)) {
            throw new ConsentRequiredException(PatientErrorCodes.CONSENT_REQUIRED, "no consent to access safety info for " + patient.id());
        }
    }
}
