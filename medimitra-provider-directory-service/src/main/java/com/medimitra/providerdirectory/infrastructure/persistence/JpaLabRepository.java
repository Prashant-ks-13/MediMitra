package com.medimitra.providerdirectory.infrastructure.persistence;

import com.medimitra.providerdirectory.application.port.LabRepository;
import com.medimitra.providerdirectory.domain.Lab;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adapter: translates between the domain's {@link Lab} and the package-private JPA entity. Self-registering via {@code @Repository}. */
@Repository
public class JpaLabRepository implements LabRepository {

    private final LabJpaRepository jpaRepository;

    public JpaLabRepository(LabJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Lab> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaLabRepository::toDomain);
    }

    @Override
    public void save(Lab lab) {
        jpaRepository.save(new LabJpaEntity(
                lab.id(), lab.name(), lab.city(), lab.address(), lab.accreditation(), lab.homeCollection(), lab.resultSigningKey(),
                lab.createdAt()));
    }

    private static Lab toDomain(LabJpaEntity entity) {
        return new Lab(
                entity.getId(), entity.getName(), entity.getCity(), entity.getAddress(), entity.getAccreditation(),
                entity.isHomeCollection(), entity.getResultSigningKey(), entity.getCreatedAt());
    }
}
