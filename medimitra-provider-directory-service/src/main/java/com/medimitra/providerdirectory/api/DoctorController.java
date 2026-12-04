package com.medimitra.providerdirectory.api;

import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.providerdirectory.application.DoctorProfileService;
import com.medimitra.providerdirectory.application.DoctorVerificationService;
import com.medimitra.providerdirectory.domain.Doctor;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/doctors/{id}} — {@code GET} is open to any authenticated caller (not protected
 * health data, same reasoning Scheduling already documented); {@code PUT .../profile} is
 * owner-only (checked inside {@link DoctorProfileService}); {@code verify}/{@code reject} are
 * {@code ADMIN}-only (checked via {@code @PreAuthorize} inside {@link DoctorVerificationService}).
 */
@RestController
@RequestMapping("/api/v1/doctors")
public class DoctorController {

    private final DoctorProfileService profileService;
    private final DoctorVerificationService verificationService;

    public DoctorController(DoctorProfileService profileService, DoctorVerificationService verificationService) {
        this.profileService = profileService;
        this.verificationService = verificationService;
    }

    @GetMapping("/{id}")
    public DoctorResponse get(@PathVariable UUID id) {
        return DoctorResponse.from(profileService.getProfile(id));
    }

    @PutMapping("/{id}/profile")
    public DoctorResponse completeProfile(@PathVariable UUID id, @Valid @RequestBody CompleteDoctorProfileRequest request) {
        Doctor updated = profileService.completeProfile(
                id, currentUserId(), request.licenceNumber(), request.specialties(), request.clinicIds(), request.languages());
        return DoctorResponse.from(updated);
    }

    @PostMapping("/{id}/verify")
    public DoctorResponse verify(@PathVariable UUID id) {
        return DoctorResponse.from(verificationService.verify(id));
    }

    @PostMapping("/{id}/reject")
    public DoctorResponse reject(@PathVariable UUID id, @Valid @RequestBody RejectDoctorRequest request) {
        return DoctorResponse.from(verificationService.reject(id, request.reason()));
    }

    private static UUID currentUserId() {
        AuthenticatedPrincipal principal = (AuthenticatedPrincipal) SecurityContextHolder.getContext().getAuthentication();
        return principal.subject().value();
    }
}
