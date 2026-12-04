package com.medimitra.providerdirectory.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.providerdirectory.ProviderDirectoryErrorCodes;
import com.medimitra.providerdirectory.application.port.LabRepository;
import com.medimitra.providerdirectory.domain.Lab;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

/** Backs {@code POST /labs} ({@code ADMIN}-only, see {@link Lab}'s Javadoc) and {@code GET /labs/{id}}. */
public class LabService {

    private final LabRepository repository;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public LabService(LabRepository repository, ClockProvider clockProvider, IdGenerator idGenerator) {
        this.repository = repository;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Lab createLab(String name, String city, String address, String accreditation, boolean homeCollection, String resultSigningKey) {
        Lab lab = Lab.create(idGenerator.newId(), name, city, address, accreditation, homeCollection, resultSigningKey, clockProvider.now());
        repository.save(lab);
        return lab;
    }

    public Lab getLab(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(ProviderDirectoryErrorCodes.LAB_NOT_FOUND, "no lab " + id));
    }
}
