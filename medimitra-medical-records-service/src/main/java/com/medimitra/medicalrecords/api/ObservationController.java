package com.medimitra.medicalrecords.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.medicalrecords.application.ObservationService;
import com.medimitra.medicalrecords.domain.Observation;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/records/{patientId}/observations} — authorization is entirely {@code @RequiresConsent} on {@link ObservationService}, not checked here. */
@RestController
@RequestMapping("/api/v1/records/{patientId}/observations")
public class ObservationController {

    private final ObservationService service;

    public ObservationController(ObservationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObservationResponse record(@PathVariable UUID patientId, @Valid @RequestBody RecordObservationRequest request) {
        Observation observation = service.recordObservation(
                patientId, currentPrincipal().region(), request.testCode(), request.testName(), request.value(), request.unit(),
                request.refLow(), request.refHigh(), request.observedAt(), request.sourceDocumentId());
        return ObservationResponse.from(observation);
    }

    @PostMapping("/{id}/correct")
    public ObservationResponse correct(@PathVariable UUID patientId, @PathVariable UUID id, @Valid @RequestBody CorrectObservationRequest request) {
        Observation corrected = service.correct(patientId, id, currentPrincipal().subject().value(), request.newValue(), request.reason());
        return ObservationResponse.from(corrected);
    }

    private static AuthenticatedPrincipal currentPrincipal() {
        return (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
    }
}
