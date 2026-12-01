package com.medimitra.scheduling.infrastructure.persistence;

import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.Slot;
import com.medimitra.scheduling.domain.SlotStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link Slot} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — a factory method in a different package couldn't reference the package-private
 * {@link SlotJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaSlotRepository implements SlotRepository {

    private final SlotJpaRepository jpaRepository;

    public JpaSlotRepository(SlotJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Slot> findByDoctorIdAndTimeRange(UUID doctorId, Instant from, Instant to) {
        return jpaRepository
                .findByDoctorIdAndStartAtGreaterThanEqualAndEndAtLessThanEqual(doctorId, from, to)
                .stream()
                .map(JpaSlotRepository::toDomain)
                .toList();
    }

    @Override
    public Optional<Slot> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaSlotRepository::toDomain);
    }

    @Override
    public boolean tryHold(UUID slotId, UUID holdId, Instant heldUntil, Instant now) {
        return jpaRepository.tryHold(slotId, holdId, heldUntil, now) == 1;
    }

    @Override
    public void release(UUID slotId, UUID holdId) {
        jpaRepository.release(slotId, holdId);
    }

    @Override
    public boolean markBooked(UUID slotId, UUID holdId) {
        return jpaRepository.markBooked(slotId, holdId) == 1;
    }

    @Override
    public List<Slot> findExpiredHolds(Instant now) {
        return jpaRepository.findByStatusAndHeldUntilLessThan(SlotStatus.HELD.name(), now).stream().map(JpaSlotRepository::toDomain).toList();
    }

    @Override
    public void saveAll(List<Slot> slots) {
        jpaRepository.saveAll(slots
                .stream()
                .map(slot -> new SlotJpaEntity(
                        slot.id(), slot.doctorId(), slot.startAt(), slot.endAt(), slot.status().name(), slot.holdId(), slot.heldUntil(),
                        slot.version()))
                .toList());
    }

    private static Slot toDomain(SlotJpaEntity entity) {
        return new Slot(
                entity.getId(), entity.getDoctorId(), entity.getStartAt(), entity.getEndAt(), SlotStatus.valueOf(entity.getStatus()),
                entity.getHoldId(), entity.getHeldUntil(), entity.getVersion());
    }
}
