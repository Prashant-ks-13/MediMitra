package com.medimitra.scheduling.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Package-private: only {@link JpaSlotRepository} should talk to Spring Data directly. */
interface SlotJpaRepository extends JpaRepository<SlotJpaEntity, UUID> {
    List<SlotJpaEntity> findByDoctorIdAndStartAtGreaterThanEqualAndEndAtLessThanEqual(UUID doctorId, Instant from, Instant to);

    List<SlotJpaEntity> findByStatusAndHeldUntilLessThan(String status, Instant now);

    /**
     * README section 10.4's exact atomic conditional claim, one SQL statement: exactly one
     * concurrent caller gets {@code 1} back, everyone else gets {@code 0} — {@code :now} is bound
     * explicitly (not the database's own {@code now()}) so this stays testable against a fixed
     * {@code ClockProvider} and portable between H2 and Postgres.
     */
    @Modifying(clearAutomatically = true)
    @Query(
            value = "UPDATE slot SET status = 'HELD', hold_id = :holdId, held_until = :heldUntil, version = version + 1 "
                    + "WHERE id = :slotId AND (status = 'OPEN' OR (status = 'HELD' AND held_until < :now))",
            nativeQuery = true)
    int tryHold(@Param("slotId") UUID slotId, @Param("holdId") UUID holdId, @Param("heldUntil") Instant heldUntil, @Param("now") Instant now);

    /** Only releases if {@code holdId} still matches the slot's current hold — see {@code SlotRepository.release}'s Javadoc for why. */
    @Modifying(clearAutomatically = true)
    @Query(
            value = "UPDATE slot SET status = 'OPEN', hold_id = NULL, held_until = NULL, version = version + 1 "
                    + "WHERE id = :slotId AND hold_id = :holdId",
            nativeQuery = true)
    int release(@Param("slotId") UUID slotId, @Param("holdId") UUID holdId);

    /** Only books if {@code holdId} still matches a currently-{@code HELD} slot — see {@code SlotRepository.markBooked}'s Javadoc for why. */
    @Modifying(clearAutomatically = true)
    @Query(
            value = "UPDATE slot SET status = 'BOOKED', held_until = NULL, version = version + 1 "
                    + "WHERE id = :slotId AND hold_id = :holdId AND status = 'HELD'",
            nativeQuery = true)
    int markBooked(@Param("slotId") UUID slotId, @Param("holdId") UUID holdId);
}
