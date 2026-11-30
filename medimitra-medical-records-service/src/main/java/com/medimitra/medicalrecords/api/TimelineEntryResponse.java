package com.medimitra.medicalrecords.api;

import com.medimitra.medicalrecords.domain.TimelineEntry;
import java.time.Instant;

public record TimelineEntryResponse(String type, Instant occurredAt, EncounterResponse encounter, ObservationResponse observation) {

    public static TimelineEntryResponse from(TimelineEntry entry) {
        return switch (entry) {
            case TimelineEntry.EncounterEntry e -> new TimelineEntryResponse("ENCOUNTER", e.occurredAt(), EncounterResponse.from(e.encounter()), null);
            case TimelineEntry.ObservationEntry o -> new TimelineEntryResponse(
                    "OBSERVATION", o.occurredAt(), null, ObservationResponse.from(o.observation()));
        };
    }
}
