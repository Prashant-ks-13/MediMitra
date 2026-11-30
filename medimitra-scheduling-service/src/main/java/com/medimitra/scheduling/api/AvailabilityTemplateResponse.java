package com.medimitra.scheduling.api;

import com.medimitra.scheduling.domain.AvailabilityTemplate;
import java.util.List;
import java.util.UUID;

public record AvailabilityTemplateResponse(UUID doctorId, List<WeeklyWindowDto> windows, int slotMinutes, String zone) {

    public static AvailabilityTemplateResponse from(AvailabilityTemplate template) {
        return new AvailabilityTemplateResponse(
                template.doctorId(), template.windows().stream().map(WeeklyWindowDto::from).toList(), template.slotMinutes(),
                template.zone().getId());
    }
}
