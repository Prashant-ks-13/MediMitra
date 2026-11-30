package com.medimitra.scheduling.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.scheduling.application.AvailabilityService;
import com.medimitra.scheduling.domain.AvailabilityTemplate;
import com.medimitra.scheduling.domain.Slot;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/doctors/{doctorId}} — template/publish are doctor-only; slots is a plain authenticated read (see {@link AvailabilityService}'s Javadoc). */
@RestController
@RequestMapping("/api/v1/doctors/{doctorId}")
public class AvailabilityController {

    private final AvailabilityService service;

    public AvailabilityController(AvailabilityService service) {
        this.service = service;
    }

    @PostMapping("/availability-template")
    public AvailabilityTemplateResponse setTemplate(@PathVariable UUID doctorId, @Valid @RequestBody SetAvailabilityTemplateRequest request) {
        AvailabilityTemplate template = service.setTemplate(
                doctorId, currentUserId(), request.windows().stream().map(WeeklyWindowDto::toDomain).toList(), request.slotMinutes(),
                ZoneId.of(request.zone()));
        return AvailabilityTemplateResponse.from(template);
    }

    @PostMapping("/slots/publish")
    public List<SlotResponse> publishWeek(@PathVariable UUID doctorId, @Valid @RequestBody PublishSlotsRequest request) {
        return service.publishWeek(doctorId, currentUserId(), request.weekStart()).stream().map(SlotResponse::from).toList();
    }

    @GetMapping("/slots")
    public List<SlotResponse> slots(
            @PathVariable UUID doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return service.slots(doctorId, from, to).stream().map(SlotResponse::from).toList();
    }

    private static UUID currentUserId() {
        AuthenticatedPrincipal principal = (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
        return principal.subject().value();
    }
}
