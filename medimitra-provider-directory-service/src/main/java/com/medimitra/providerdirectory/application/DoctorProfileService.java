package com.medimitra.providerdirectory.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.providerdirectory.ProviderDirectoryErrorCodes;
import com.medimitra.providerdirectory.application.port.DoctorRepository;
import com.medimitra.providerdirectory.domain.Doctor;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code GET/PUT /doctors/{id}/profile}. Reads are open to any authenticated caller — a
 * doctor's own listing is not protected health data (README section 3.1, same reasoning Scheduling
 * already documented for slot availability) — but only the doctor themselves may edit it.
 */
public class DoctorProfileService {

    private final DoctorRepository repository;
    private final ClockProvider clockProvider;

    public DoctorProfileService(DoctorRepository repository, ClockProvider clockProvider) {
        this.repository = repository;
        this.clockProvider = clockProvider;
    }

    public Doctor getProfile(UUID doctorId) {
        return find(doctorId);
    }

    @Transactional
    public Doctor completeProfile(
            UUID doctorId,
            UUID requestingUserId,
            String licenceNumber,
            Set<String> specialties,
            Set<UUID> clinicIds,
            Set<String> languages,
            Money consultationFee) {
        Doctor existing = find(doctorId);
        if (!existing.isOwnedBy(requestingUserId)) {
            throw new ConsentRequiredException(ProviderDirectoryErrorCodes.NOT_THIS_DOCTOR, "caller is not doctor " + doctorId);
        }
        Instant now = clockProvider.now();
        Doctor updated = existing.withProfile(licenceNumber, specialties, clinicIds, languages, consultationFee, now);
        repository.save(updated);
        return updated;
    }

    private Doctor find(UUID doctorId) {
        return repository
                .findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException(ProviderDirectoryErrorCodes.DOCTOR_NOT_FOUND, "no doctor " + doctorId));
    }
}
