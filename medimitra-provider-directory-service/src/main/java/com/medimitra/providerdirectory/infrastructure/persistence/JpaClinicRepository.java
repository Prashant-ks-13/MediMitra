package com.medimitra.providerdirectory.infrastructure.persistence;

import com.medimitra.providerdirectory.application.port.ClinicRepository;
import com.medimitra.providerdirectory.domain.Clinic;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adapter: translates between the domain's {@link Clinic} and the package-private JPA entity. Self-registering via {@code @Repository}. */
@Repository
public class JpaClinicRepository implements ClinicRepository {

    private final ClinicJpaRepository jpaRepository;

    public JpaClinicRepository(ClinicJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Clinic> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaClinicRepository::toDomain);
    }

    @Override
    public void save(Clinic clinic) {
        jpaRepository.save(new ClinicJpaEntity(clinic.id(), clinic.name(), clinic.city(), clinic.address(), clinic.createdAt()));
    }

    private static Clinic toDomain(ClinicJpaEntity entity) {
        return new Clinic(entity.getId(), entity.getName(), entity.getCity(), entity.getAddress(), entity.getCreatedAt());
    }
}
