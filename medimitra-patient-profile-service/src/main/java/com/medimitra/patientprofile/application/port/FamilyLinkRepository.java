package com.medimitra.patientprofile.application.port;

import com.medimitra.patientprofile.domain.FamilyLink;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface FamilyLinkRepository {
    Optional<FamilyLink> findById(UUID id);

    Optional<FamilyLink> findByInvitationTokenHash(String tokenHash);

    List<FamilyLink> findByPatientId(UUID patientId);

    void save(FamilyLink link);
}
