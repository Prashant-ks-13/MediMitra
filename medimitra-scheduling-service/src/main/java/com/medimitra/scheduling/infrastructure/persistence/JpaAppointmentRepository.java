package com.medimitra.scheduling.infrastructure.persistence;

import com.medimitra.scheduling.application.port.AppointmentRepository;
import com.medimitra.scheduling.domain.Appointment;
import com.medimitra.scheduling.domain.AppointmentStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link Appointment} and the package-private JPA
 * entity. Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in
 * {@code config} — a factory method in a different package couldn't reference the package-private
 * {@link AppointmentJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaAppointmentRepository implements AppointmentRepository {

    private final AppointmentJpaRepository jpaRepository;

    public JpaAppointmentRepository(AppointmentJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Appointment> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaAppointmentRepository::toDomain);
    }

    @Override
    public void save(Appointment appointment) {
        jpaRepository.save(new AppointmentJpaEntity(
                appointment.id(), appointment.slotId(), appointment.holdId(), appointment.patientId(), appointment.bookedBy(),
                appointment.mode(), appointment.status().name(), appointment.cancelledReason(), appointment.createdAt(),
                appointment.updatedAt()));
    }

    private static Appointment toDomain(AppointmentJpaEntity entity) {
        return new Appointment(
                entity.getId(), entity.getSlotId(), entity.getHoldId(), entity.getPatientId(), entity.getBookedBy(), entity.getMode(),
                AppointmentStatus.valueOf(entity.getStatus()), entity.getCancelledReason(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
