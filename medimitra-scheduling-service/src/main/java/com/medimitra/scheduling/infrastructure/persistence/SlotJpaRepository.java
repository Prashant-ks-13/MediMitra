package com.medimitra.scheduling.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaSlotRepository} should talk to Spring Data directly. */
interface SlotJpaRepository extends JpaRepository<SlotJpaEntity, UUID> {
    List<SlotJpaEntity> findByDoctorIdAndStartAtGreaterThanEqualAndEndAtLessThanEqual(UUID doctorId, Instant from, Instant to);
}
