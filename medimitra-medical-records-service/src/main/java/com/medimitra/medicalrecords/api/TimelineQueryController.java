package com.medimitra.medicalrecords.api;

import com.medimitra.medicalrecords.application.TimelineQueryService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/records/{patientId}/timeline} and {@code /observations} — authorization is entirely {@code @RequiresConsent} on {@link TimelineQueryService}, not checked here. */
@RestController
@RequestMapping("/api/v1/records/{patientId}")
public class TimelineQueryController {

    private final TimelineQueryService service;

    public TimelineQueryController(TimelineQueryService service) {
        this.service = service;
    }

    @GetMapping("/timeline")
    public List<TimelineEntryResponse> timeline(
            @PathVariable UUID patientId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return service.timeline(patientId, from, to).stream().map(TimelineEntryResponse::from).toList();
    }

    @GetMapping("/observations")
    public List<ObservationResponse> observations(@PathVariable UUID patientId, @RequestParam(required = false) String testCode) {
        return service.observations(patientId, testCode).stream().map(ObservationResponse::from).toList();
    }
}
