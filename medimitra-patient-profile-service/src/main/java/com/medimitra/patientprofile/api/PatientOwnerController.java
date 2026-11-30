package com.medimitra.patientprofile.api;

import com.medimitra.patientprofile.application.PatientOwnerLookupService;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/patients/{id}/owner} — requires a valid token (not in {@link com.medimitra.patientprofile.config.SecurityConfig}'s
 * permitAll list), same as every other endpoint here; callers are other services acquiring a
 * service-to-service token via {@code common-security}'s {@code ServiceTokenProvider}, not end
 * users — unlike {@link com.medimitra.patientprofile.api.PatientController}, this is NOT owner-only.
 */
@RestController
@RequestMapping("/api/v1/patients/{patientId}/owner")
public class PatientOwnerController {

    private final PatientOwnerLookupService service;

    public PatientOwnerController(PatientOwnerLookupService service) {
        this.service = service;
    }

    @GetMapping
    public PatientOwnerResponse get(@PathVariable UUID patientId) {
        return new PatientOwnerResponse(service.findOwnerUserId(patientId));
    }
}
