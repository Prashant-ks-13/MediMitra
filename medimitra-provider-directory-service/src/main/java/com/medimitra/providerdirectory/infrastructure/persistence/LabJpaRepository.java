package com.medimitra.providerdirectory.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaLabRepository} and {@link JpaSearchIndexAdapter} in this same package may use it directly. */
interface LabJpaRepository extends JpaRepository<LabJpaEntity, UUID> {

    List<LabJpaEntity> findByCity(String city);
}
