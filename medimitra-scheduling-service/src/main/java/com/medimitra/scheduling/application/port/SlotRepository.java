package com.medimitra.scheduling.application.port;

import com.medimitra.scheduling.domain.Slot;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port the application layer depends on; {@code infrastructure.persistence} provides the JPA
 * adapter. {@code markBooked} (README section 11.9's {@code <<port>>} {@code SlotRepository}) is
 * not added here — it belongs to the CONFIRMED transition, which is deferred until Payment exists.
 */
public interface SlotRepository {
    List<Slot> findByDoctorIdAndTimeRange(UUID doctorId, Instant from, Instant to);

    Optional<Slot> findById(UUID id);

    void saveAll(List<Slot> slots);

    /** README section 10.4's atomic conditional claim — exactly one concurrent caller gets {@code true}, in one SQL statement. */
    boolean tryHold(UUID slotId, UUID holdId, Instant heldUntil, Instant now);

    /** Releases the slot back to {@code OPEN} only if {@code holdId} still matches the current hold — a stale/foreign hold can't release someone else's. */
    void release(UUID slotId, UUID holdId);

    /** Slots still {@code HELD} whose {@code heldUntil} has passed — what the hold-expiry job works through. */
    List<Slot> findExpiredHolds(Instant now);
}
