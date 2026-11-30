package com.medimitra.scheduling.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaAppointmentRepository} should talk to Spring Data directly. */
interface AppointmentJpaRepository extends JpaRepository<AppointmentJpaEntity, UUID> {
    Optional<AppointmentJpaEntity> findBySlotIdAndHoldId(UUID slotId, UUID holdId);
}
