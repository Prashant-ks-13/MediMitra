package com.medimitra.providerdirectory.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaClinicRepository} and {@link JpaSearchIndexAdapter} in this same package may use it directly. */
interface ClinicJpaRepository extends JpaRepository<ClinicJpaEntity, UUID> {

    List<ClinicJpaEntity> findByCity(String city);
}
