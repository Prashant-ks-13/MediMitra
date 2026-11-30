package com.medimitra.identityaccess.application;

import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.identityaccess.IdentityErrorCodes;
import com.medimitra.identityaccess.application.port.UserAccountRepository;
import com.medimitra.identityaccess.domain.UserAccount;

/** Backs {@code GET /users/by-email} — the one cross-service lookup other services use to confirm an account exists before referencing its user id. */
public class UserLookupService {

    private final UserAccountRepository repository;

    public UserLookupService(UserAccountRepository repository) {
        this.repository = repository;
    }

    public UserAccount findByEmail(String email) {
        return repository
                .findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(IdentityErrorCodes.ACCOUNT_NOT_FOUND, "no account for " + email));
    }
}
