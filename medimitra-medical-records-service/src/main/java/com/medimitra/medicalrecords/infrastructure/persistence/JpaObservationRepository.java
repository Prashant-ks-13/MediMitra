package com.medimitra.medicalrecords.infrastructure.persistence;

import com.medimitra.common.core.Region;
import com.medimitra.medicalrecords.application.port.ObservationRepository;
import com.medimitra.medicalrecords.domain.Observation;
import com.medimitra.medicalrecords.domain.ObservationFlag;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link Observation} and the package-private JPA
 * entity. Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in
 * {@code config} — a factory method in a different package couldn't reference the package-private
 * {@link ObservationJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaObservationRepository implements ObservationRepository {

    private final ObservationJpaRepository jpaRepository;

    public JpaObservationRepository(ObservationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Observation> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaObservationRepository::toDomain);
    }

    @Override
    public List<Observation> findByPatientId(UUID patientId) {
        return jpaRepository.findByPatientId(patientId).stream().map(JpaObservationRepository::toDomain).toList();
    }

    @Override
    public List<Observation> findByPatientIdAndTestCode(UUID patientId, String testCode) {
        return jpaRepository.findByPatientIdAndTestCode(patientId, testCode).stream().map(JpaObservationRepository::toDomain).toList();
    }

    @Override
    public void save(Observation observation) {
        jpaRepository.save(new ObservationJpaEntity(
                observation.id(), observation.patientId(), observation.region().name(), observation.testCode(), observation.testName(),
                observation.value(), observation.unit(), observation.refLow(), observation.refHigh(), observation.flag().name(),
                observation.observedAt(), observation.sourceDocumentId(), observation.version(), observation.updatedAt()));
    }

    private static Observation toDomain(ObservationJpaEntity entity) {
        return new Observation(
                entity.getId(), entity.getPatientId(), Region.valueOf(entity.getRegion()), entity.getTestCode(), entity.getTestName(),
                entity.getValue(), entity.getUnit(), entity.getRefLow(), entity.getRefHigh(), ObservationFlag.valueOf(entity.getFlag()),
                entity.getObservedAt(), entity.getSourceDocumentId(), entity.getVersion(), entity.getUpdatedAt());
    }
}
