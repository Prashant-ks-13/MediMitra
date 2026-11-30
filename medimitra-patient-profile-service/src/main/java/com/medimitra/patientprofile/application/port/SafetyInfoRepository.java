package com.medimitra.patientprofile.application.port;

import com.medimitra.patientprofile.domain.SafetyInfo;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface SafetyInfoRepository {
    Optional<SafetyInfo> findByPatientId(UUID patientId);

    void save(SafetyInfo safetyInfo);
}
