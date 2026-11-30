package com.medimitra.patientprofile.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.patientprofile.application.FamilyLinkService;
import com.medimitra.patientprofile.domain.FamilyLink;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/patients/{id}/family} — owner-only invite/list/remove (README section 6). */
@RestController
@RequestMapping("/api/v1/patients/{patientId}/family")
public class PatientFamilyController {

    private final FamilyLinkService service;

    public PatientFamilyController(FamilyLinkService service) {
        this.service = service;
    }

    @PostMapping
    public FamilyLinkResponse invite(@PathVariable UUID patientId, @Valid @RequestBody InviteCaregiverRequest request) {
        FamilyLink link = service.invite(patientId, currentUserId(), request.contactEmail(), request.relationship());
        return FamilyLinkResponse.from(link);
    }

    @GetMapping
    public List<FamilyLinkResponse> list(@PathVariable UUID patientId) {
        return service.list(patientId, currentUserId()).stream().map(FamilyLinkResponse::from).toList();
    }

    @DeleteMapping("/{linkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID patientId, @PathVariable UUID linkId) {
        service.remove(patientId, currentUserId(), linkId);
    }

    private static UUID currentUserId() {
        AuthenticatedPrincipal principal = (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
        return principal.subject().value();
    }
}
