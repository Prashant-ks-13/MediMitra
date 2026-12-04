package com.medimitra.providerdirectory.api;

import com.medimitra.providerdirectory.application.LabService;
import com.medimitra.providerdirectory.domain.Lab;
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

/** {@code /api/v1/labs} — {@code POST} is {@code ADMIN}-only (checked inside {@link LabService}, see {@code Lab}'s Javadoc); {@code GET} is open to any authenticated caller. */
@RestController
@RequestMapping("/api/v1/labs")
public class LabController {

    private final LabService service;

    public LabController(LabService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LabResponse create(@Valid @RequestBody CreateLabRequest request) {
        Lab lab = service.createLab(request.name(), request.city(), request.address(), request.accreditation(), request.homeCollection());
        return LabResponse.from(lab);
    }

    @GetMapping("/{id}")
    public LabResponse get(@PathVariable UUID id) {
        return LabResponse.from(service.getLab(id));
    }
}
