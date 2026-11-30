package com.medimitra.consentaccess.infrastructure.persistence;

import com.medimitra.common.core.Region;
import com.medimitra.consentaccess.application.port.ConsentRepository;
import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.ConsentStatus;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link Consent} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — a factory method in a different package couldn't reference the package-private
 * {@link ConsentJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaConsentRepository implements ConsentRepository {

    private final ConsentJpaRepository jpaRepository;

    public JpaConsentRepository(ConsentJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Consent> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaConsentRepository::toDomain);
    }

    @Override
    public List<Consent> findByPatientId(UUID patientId) {
        return jpaRepository.findByPatientId(patientId).stream().map(JpaConsentRepository::toDomain).toList();
    }

    @Override
    public void save(Consent consent) {
        jpaRepository.save(new ConsentJpaEntity(
                consent.id(), consent.patientId(), consent.region().name(), consent.granteeId(), consent.granteeType().name(),
                consent.scopes().stream().map(Enum::name).toList(), consent.actions().stream().map(Enum::name).toList(),
                consent.purpose(), consent.validUntil(), consent.status().name(), consent.grantedAt(), consent.updatedAt()));
    }

    private static Consent toDomain(ConsentJpaEntity entity) {
        Set<DataScope> scopes = entity.getScopes().stream().map(DataScope::valueOf).collect(Collectors.toSet());
        Set<ConsentAction> actions = entity.getActions().stream().map(ConsentAction::valueOf).collect(Collectors.toSet());
        return new Consent(
                entity.getId(), entity.getPatientId(), Region.valueOf(entity.getRegion()), entity.getGranteeId(),
                GranteeType.valueOf(entity.getGranteeType()), scopes, actions, entity.getPurpose(), entity.getValidUntil(),
                ConsentStatus.valueOf(entity.getStatus()), entity.getGrantedAt(), entity.getUpdatedAt());
    }
}
