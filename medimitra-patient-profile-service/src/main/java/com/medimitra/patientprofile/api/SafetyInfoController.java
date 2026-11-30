package com.medimitra.patientprofile.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.patientprofile.application.SafetyInfoService;
import com.medimitra.patientprofile.domain.Allergy;
import com.medimitra.patientprofile.domain.EmergencyContact;
import com.medimitra.patientprofile.domain.SafetyInfo;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/patients/{id}/safety-info} — owner-only (see {@link SafetyInfoService}'s Javadoc). */
@RestController
@RequestMapping("/api/v1/patients/{patientId}/safety-info")
public class SafetyInfoController {

    private final SafetyInfoService service;

    public SafetyInfoController(SafetyInfoService service) {
        this.service = service;
    }

    @GetMapping
    public SafetyInfoResponse get(@PathVariable UUID patientId) {
        return SafetyInfoResponse.from(service.get(patientId, currentUserId()));
    }

    @PutMapping
    public SafetyInfoResponse update(@PathVariable UUID patientId, @Valid @RequestBody UpdateSafetyInfoRequest request) {
        SafetyInfo updated = service.update(
                patientId, currentUserId(), toDomainAllergies(request.allergies()), toDomainContacts(request.emergencyContacts()));
        return SafetyInfoResponse.from(updated);
    }

    private static UUID currentUserId() {
        AuthenticatedPrincipal principal = (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
        return principal.subject().value();
    }

    private static List<Allergy> toDomainAllergies(List<AllergyDto> allergies) {
        return allergies == null ? List.of() : allergies.stream().map(AllergyDto::toDomain).toList();
    }

    private static List<EmergencyContact> toDomainContacts(List<EmergencyContactDto> contacts) {
        return contacts == null ? List.of() : contacts.stream().map(EmergencyContactDto::toDomain).toList();
    }
}
