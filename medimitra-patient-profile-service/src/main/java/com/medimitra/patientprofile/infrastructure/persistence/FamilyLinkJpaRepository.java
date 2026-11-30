package com.medimitra.patientprofile.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaFamilyLinkRepository} should talk to Spring Data directly. */
interface FamilyLinkJpaRepository extends JpaRepository<FamilyLinkJpaEntity, UUID> {
    Optional<FamilyLinkJpaEntity> findByInvitationTokenHash(String invitationTokenHash);

    List<FamilyLinkJpaEntity> findByPatientId(UUID patientId);
}
