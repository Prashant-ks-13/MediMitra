package com.medimitra.providerdirectory.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaDoctorRepository} and {@link JpaSearchIndexAdapter} in this same package may use it directly. */
interface DoctorJpaRepository extends JpaRepository<DoctorJpaEntity, UUID> {

    List<DoctorJpaEntity> findByStatus(String status);

    /** Spring Data's derived-query support for an {@code @ElementCollection} — generates a {@code :specialty MEMBER OF d.specialties} check. */
    List<DoctorJpaEntity> findByStatusAndSpecialtiesContaining(String status, String specialty);
}
