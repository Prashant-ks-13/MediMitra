package com.medimitra.providerdirectory.api;

import com.medimitra.providerdirectory.application.ClinicService;
import com.medimitra.providerdirectory.domain.Clinic;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/clinics} — {@code POST} is {@code ADMIN}-only (checked inside {@link ClinicService}); {@code GET} is open to any authenticated caller. */
@RestController
@RequestMapping("/api/v1/clinics")
public class ClinicController {

    private final ClinicService service;

    public ClinicController(ClinicService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClinicResponse create(@Valid @RequestBody CreateClinicRequest request) {
        Clinic clinic = service.createClinic(request.name(), request.city(), request.address());
        return ClinicResponse.from(clinic);
    }

    @GetMapping("/{id}")
    public ClinicResponse get(@PathVariable UUID id) {
        return ClinicResponse.from(service.getClinic(id));
    }
}
