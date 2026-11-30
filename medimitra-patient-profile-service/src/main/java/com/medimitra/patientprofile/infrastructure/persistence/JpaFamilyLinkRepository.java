package com.medimitra.patientprofile.infrastructure.persistence;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.patientprofile.application.port.FamilyLinkRepository;
import com.medimitra.patientprofile.domain.FamilyLink;
import com.medimitra.patientprofile.domain.FamilyLinkStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link FamilyLink} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — a factory method in a different package couldn't reference the package-private
 * {@link FamilyLinkJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaFamilyLinkRepository implements FamilyLinkRepository {

    private final FamilyLinkJpaRepository jpaRepository;

    public JpaFamilyLinkRepository(FamilyLinkJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<FamilyLink> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaFamilyLinkRepository::toDomain);
    }

    @Override
    public Optional<FamilyLink> findByInvitationTokenHash(String tokenHash) {
        return jpaRepository.findByInvitationTokenHash(tokenHash).map(JpaFamilyLinkRepository::toDomain);
    }

    @Override
    public List<FamilyLink> findByPatientId(UUID patientId) {
        return jpaRepository.findByPatientId(patientId).stream().map(JpaFamilyLinkRepository::toDomain).toList();
    }

    @Override
    public void save(FamilyLink link) {
        jpaRepository.save(new FamilyLinkJpaEntity(
                link.id(), link.patientId(), link.caregiverUserId(), link.contactEmail(), link.relationship().name(),
                link.status().name(), link.invitationTokenHash(), link.invitationExpiresAt(), link.invitedAt(), link.respondedAt()));
    }

    private static FamilyLink toDomain(FamilyLinkJpaEntity entity) {
        return new FamilyLink(
                entity.getId(), entity.getPatientId(), entity.getCaregiverUserId(), entity.getContactEmail(),
                Relationship.valueOf(entity.getRelationship()), FamilyLinkStatus.valueOf(entity.getStatus()),
                entity.getInvitationTokenHash(), entity.getInvitationExpiresAt(), entity.getInvitedAt(), entity.getRespondedAt());
    }
}
