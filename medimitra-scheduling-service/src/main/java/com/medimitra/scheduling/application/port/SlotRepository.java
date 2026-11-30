package com.medimitra.scheduling.application.port;

import com.medimitra.scheduling.domain.Slot;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port the application layer depends on; {@code infrastructure.persistence} provides the JPA
 * adapter. {@code tryHold}/{@code markBooked}/{@code release} (README section 11.9's
 * {@code <<port>>} {@code SlotRepository}) are added by the hold-and-cancel feature — this branch
 * only needs generation and querying.
 */
public interface SlotRepository {
    List<Slot> findByDoctorIdAndTimeRange(UUID doctorId, Instant from, Instant to);

    void saveAll(List<Slot> slots);
}
