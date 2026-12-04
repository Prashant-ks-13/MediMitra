package com.medimitra.providerdirectory.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.providerdirectory.ProviderDirectoryErrorCodes;
import com.medimitra.providerdirectory.application.port.ClinicRepository;
import com.medimitra.providerdirectory.domain.Clinic;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

/** Backs {@code POST /clinics} ({@code ADMIN}-only, see {@link Clinic}'s Javadoc) and {@code GET /clinics/{id}}. */
public class ClinicService {

    private final ClinicRepository repository;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public ClinicService(ClinicRepository repository, ClockProvider clockProvider, IdGenerator idGenerator) {
        this.repository = repository;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Clinic createClinic(String name, String city, String address) {
        Clinic clinic = Clinic.create(idGenerator.newId(), name, city, address, clockProvider.now());
        repository.save(clinic);
        return clinic;
    }

    public Clinic getClinic(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(ProviderDirectoryErrorCodes.CLINIC_NOT_FOUND, "no clinic " + id));
    }
}
