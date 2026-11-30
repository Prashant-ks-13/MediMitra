package com.medimitra.medicalrecords.infrastructure.persistence;

import com.medimitra.medicalrecords.application.port.RecordVersionRepository;
import com.medimitra.medicalrecords.domain.RecordVersion;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link RecordVersion} and the package-private JPA
 * entity. Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in
 * {@code config} — a factory method in a different package couldn't reference the package-private
 * {@link RecordVersionJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaRecordVersionRepository implements RecordVersionRepository {

    private final RecordVersionJpaRepository jpaRepository;

    public JpaRecordVersionRepository(RecordVersionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(RecordVersion version) {
        jpaRepository.save(new RecordVersionJpaEntity(
                version.id(), version.entityType(), version.entityId(), version.snapshotJson(), version.contentHash(), version.changedBy(),
                version.reason(), version.changedAt()));
    }
}
