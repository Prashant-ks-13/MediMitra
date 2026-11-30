package com.medimitra.patientprofile.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.patientprofile.application.FamilyLinkService;
import com.medimitra.patientprofile.domain.FamilyLink;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/family-links/accept} — deliberately NOT nested under {@code /patients/{id}}: the
 * caregiver accepting an invite doesn't know (or need) the patient id, only the token from the
 * invitation they received.
 */
@RestController
@RequestMapping("/api/v1/family-links")
public class FamilyLinkAcceptanceController {

    private final FamilyLinkService service;

    public FamilyLinkAcceptanceController(FamilyLinkService service) {
        this.service = service;
    }

    @PostMapping("/accept")
    public FamilyLinkResponse accept(@Valid @RequestBody AcceptFamilyLinkRequest request) {
        FamilyLink link = service.accept(request.token(), currentUserId());
        return FamilyLinkResponse.from(link);
    }

    private static UUID currentUserId() {
        AuthenticatedPrincipal principal = (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
        return principal.subject().value();
    }
}
