package com.medimitra.scheduling.api;

import com.medimitra.scheduling.domain.Slot;
import com.medimitra.scheduling.domain.SlotStatus;
import java.time.Instant;
import java.util.UUID;

public record SlotResponse(UUID id, UUID doctorId, Instant startAt, Instant endAt, SlotStatus status) {

    public static SlotResponse from(Slot slot) {
        return new SlotResponse(slot.id(), slot.doctorId(), slot.startAt(), slot.endAt(), slot.status());
    }
}
