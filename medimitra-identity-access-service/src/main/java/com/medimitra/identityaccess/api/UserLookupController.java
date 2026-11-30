package com.medimitra.identityaccess.api;

import com.medimitra.identityaccess.application.UserLookupService;
import com.medimitra.identityaccess.domain.UserAccount;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/users/by-email} — requires a valid token (not in {@link com.medimitra.identityaccess.config.SecurityConfig}'s
 * permitAll list), same as every other {@code /users/**} endpoint; callers are other services
 * acquiring a service-to-service token via {@code common-security}'s {@code ServiceTokenProvider},
 * not end users. 404s rather than revealing anything beyond existence.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserLookupController {

    private final UserLookupService service;

    public UserLookupController(UserLookupService service) {
        this.service = service;
    }

    @GetMapping("/by-email")
    public UserLookupResponse byEmail(@RequestParam String email) {
        UserAccount account = service.findByEmail(email);
        return UserLookupResponse.from(account);
    }
}
