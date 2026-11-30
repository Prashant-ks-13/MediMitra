package com.medimitra.medicalrecords.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.medicalrecords.application.EncounterService;
import com.medimitra.medicalrecords.domain.Encounter;
import com.medimitra.medicalrecords.domain.PrescriptionItem;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/records/{patientId}/encounters} — authorization is entirely {@code @RequiresConsent} on {@link EncounterService}, not checked here. */
@RestController
@RequestMapping("/api/v1/records/{patientId}/encounters")
public class EncounterController {

    private final EncounterService service;

    public EncounterController(EncounterService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EncounterResponse record(@PathVariable UUID patientId, @Valid @RequestBody RecordEncounterRequest request) {
        List<List<PrescriptionItem>> prescriptionItemGroups = request
                .prescriptions() == null
                ? List.of()
                : request.prescriptions().stream().map(p -> p.items().stream().map(PrescriptionItemDto::toDomain).toList()).toList();
        Encounter encounter = service.recordEncounter(
                patientId, request.doctorId(), request.appointmentId(), currentPrincipal().region(), request.visitAt(),
                request.chiefComplaint(), request.doctorNotes(), request.source(), prescriptionItemGroups);
        return EncounterResponse.from(encounter);
    }

    private static AuthenticatedPrincipal currentPrincipal() {
        return (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
    }
}
