package com.medimitra.consentaccess.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.consentaccess.application.ConsentService;
import com.medimitra.consentaccess.domain.Consent;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/consents} — v1 is patient-only (see {@link ConsentService}'s Javadoc). */
@RestController
@RequestMapping("/api/v1/consents")
public class ConsentController {

    private final ConsentService service;

    public ConsentController(ConsentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConsentResponse grant(@Valid @RequestBody GrantConsentRequest request) {
        AuthenticatedPrincipal principal = currentPrincipal();
        Consent consent = service.grant(
                request.patientId(), principal.subject().value(), principal.region(), request.granteeId(), request.granteeType(),
                request.scopes(), request.actions(), request.purpose(), request.validUntil());
        return ConsentResponse.from(consent);
    }

    @GetMapping
    public List<ConsentResponse> list(@RequestParam UUID patientId) {
        return service.list(patientId, currentPrincipal().subject().value()).stream().map(ConsentResponse::from).toList();
    }

    @PostMapping("/{id}/revoke")
    public ConsentResponse revoke(@PathVariable UUID id, @RequestBody(required = false) RevokeConsentRequest request) {
        String reason = request == null ? null : request.reason();
        Consent revoked = service.revoke(id, currentPrincipal().subject().value(), reason);
        return ConsentResponse.from(revoked);
    }

    private static AuthenticatedPrincipal currentPrincipal() {
        return (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
    }
}
