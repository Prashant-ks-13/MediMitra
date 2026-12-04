package com.medimitra.providerdirectory.api;

import com.medimitra.common.contracts.PageResponse;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.exception.DomainValidationException;
import com.medimitra.common.security.AuthenticatedPrincipal;
import com.medimitra.providerdirectory.ProviderDirectoryErrorCodes;
import com.medimitra.providerdirectory.application.DoctorProfileService;
import com.medimitra.providerdirectory.application.DoctorVerificationService;
import com.medimitra.providerdirectory.application.ProviderSearchService;
import com.medimitra.providerdirectory.application.port.DoctorCard;
import com.medimitra.providerdirectory.application.port.DoctorSearchQuery;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/doctors} — {@code GET /{id}} and the search {@code GET} are open to any
 * authenticated caller (not protected health data, same reasoning Scheduling already documented);
 * {@code PUT .../profile} is owner-only (checked inside {@link DoctorProfileService});
 * {@code verify}/{@code reject} are {@code ADMIN}-only (checked via {@code @PreAuthorize} inside
 * {@link DoctorVerificationService}).
 */
@RestController
@RequestMapping("/api/v1/doctors")
public class DoctorController {

    private final DoctorProfileService profileService;
    private final DoctorVerificationService verificationService;
    private final ProviderSearchService searchService;

    public DoctorController(DoctorProfileService profileService, DoctorVerificationService verificationService, ProviderSearchService searchService) {
        this.profileService = profileService;
        this.verificationService = verificationService;
        this.searchService = searchService;
    }

    /** {@code date} is accepted to match README section 7's documented query shape but not used yet — see {@code DoctorSearchQuery}'s Javadoc for why. */
    @GetMapping
    public PageResponse<DoctorCardResponse> search(
            @RequestParam(required = false) String specialty,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<DoctorCard> result = searchService.searchDoctors(new DoctorSearchQuery(specialty, city, page, size));
        return new PageResponse<>(result.content().stream().map(DoctorCardResponse::from).toList(), page, size, result.totalElements());
    }

    @GetMapping("/{id}")
    public DoctorResponse get(@PathVariable UUID id) {
        return DoctorResponse.from(profileService.getProfile(id));
    }

    @PutMapping("/{id}/profile")
    public DoctorResponse completeProfile(@PathVariable UUID id, @Valid @RequestBody CompleteDoctorProfileRequest request) {
        Doctor updated = profileService.completeProfile(
                id, currentUserId(), request.licenceNumber(), request.specialties(), request.clinicIds(), request.languages(),
                toConsultationFee(request));
        return DoctorResponse.from(updated);
    }

    private static Money toConsultationFee(CompleteDoctorProfileRequest request) {
        if (request.consultationFeeMinor() == null && request.consultationFeeCurrency() == null) {
            return null;
        }
        if (request.consultationFeeMinor() == null || request.consultationFeeCurrency() == null) {
            throw new DomainValidationException(
                    ProviderDirectoryErrorCodes.INCONSISTENT_CONSULTATION_FEE, "consultationFeeMinor and consultationFeeCurrency must be given together");
        }
        return new Money(request.consultationFeeMinor(), request.consultationFeeCurrency());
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
