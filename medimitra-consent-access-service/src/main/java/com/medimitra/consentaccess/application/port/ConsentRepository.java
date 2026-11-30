package com.medimitra.consentaccess.application.port;

import com.medimitra.consentaccess.domain.Consent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface ConsentRepository {
    Optional<Consent> findById(UUID id);

    List<Consent> findByPatientId(UUID patientId);

    void save(Consent consent);
}
