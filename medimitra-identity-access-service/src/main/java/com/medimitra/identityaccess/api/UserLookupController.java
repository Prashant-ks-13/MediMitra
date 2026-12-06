package com.medimitra.identityaccess.api;

import com.medimitra.identityaccess.application.UserLookupService;
import com.medimitra.identityaccess.application.UserProfileService;
import com.medimitra.identityaccess.domain.UserAccount;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/users/**} — requires a valid token (not in {@link com.medimitra.identityaccess.config.SecurityConfig}'s
 * permitAll list), same as every other {@code /users/**} endpoint; callers are other services
 * acquiring a service-to-service token via {@code common-security}'s {@code ServiceTokenProvider},
 * not end users. 404s rather than revealing anything beyond existence. {@code byId} reuses
 * {@link UserProfileService#getProfile} — same lookup {@code GET /users/me} does, just keyed by an
 * id the caller already has instead of the caller's own JWT subject (e.g. Notification resolving a
 * userId from an event payload to that user's email).
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserLookupController {

    private final UserLookupService lookupService;
    private final UserProfileService profileService;

    public UserLookupController(UserLookupService lookupService, UserProfileService profileService) {
        this.lookupService = lookupService;
        this.profileService = profileService;
    }

    @GetMapping("/by-email")
    public UserLookupResponse byEmail(@RequestParam String email) {
        UserAccount account = lookupService.findByEmail(email);
        return UserLookupResponse.from(account);
    }

    @GetMapping("/{id}")
    public UserProfileResponse byId(@PathVariable UUID id) {
        return UserProfileResponse.from(profileService.getProfile(id));
    }
}
