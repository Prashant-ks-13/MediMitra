package com.medimitra.patientprofile.infrastructure.persistence;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.patientprofile.application.port.SafetyInfoRepository;
import com.medimitra.patientprofile.domain.Allergy;
import com.medimitra.patientprofile.domain.AllergySeverity;
import com.medimitra.patientprofile.domain.EmergencyContact;
import com.medimitra.patientprofile.domain.SafetyInfo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link SafetyInfo} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — a factory method in a different package couldn't reference the package-private
 * {@link SafetyInfoJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaSafetyInfoRepository implements SafetyInfoRepository {

    private final SafetyInfoJpaRepository jpaRepository;

    public JpaSafetyInfoRepository(SafetyInfoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<SafetyInfo> findByPatientId(UUID patientId) {
        return jpaRepository.findById(patientId).map(JpaSafetyInfoRepository::toDomain);
    }

    @Override
    public void save(SafetyInfo safetyInfo) {
        List<AllergyEmbeddable> allergies = safetyInfo
                .allergies()
                .stream()
                .map(a -> new AllergyEmbeddable(a.substance(), a.severity().name(), a.reactionNote()))
                .toList();
        List<EmergencyContactEmbeddable> emergencyContacts = safetyInfo
                .emergencyContacts()
                .stream()
                .map(c -> new EmergencyContactEmbeddable(c.name(), c.relationship().name(), c.phone()))
                .toList();
        jpaRepository.save(new SafetyInfoJpaEntity(safetyInfo.patientId(), allergies, emergencyContacts, safetyInfo.updatedAt()));
    }

    private static SafetyInfo toDomain(SafetyInfoJpaEntity entity) {
        List<Allergy> allergies = entity
                .getAllergies()
                .stream()
                .map(a -> new Allergy(a.getSubstance(), AllergySeverity.valueOf(a.getSeverity()), a.getReactionNote()))
                .toList();
        List<EmergencyContact> emergencyContacts = entity
                .getEmergencyContacts()
                .stream()
                .map(c -> new EmergencyContact(c.getName(), Relationship.valueOf(c.getRelationship()), c.getPhone()))
                .toList();
        return new SafetyInfo(entity.getPatientId(), allergies, emergencyContacts, entity.getUpdatedAt());
    }
}
