package com.medimitra.identityaccess.api;

import com.medimitra.common.contracts.event.UserRole;
import com.medimitra.identityaccess.domain.UserAccount;
import java.util.UUID;

/** Deliberately minimal: existence + id + role only, no other profile data, since this is a cross-service lookup, not a self-profile read. */
public record UserLookupResponse(UUID userId, UserRole role) {

    public static UserLookupResponse from(UserAccount account) {
        return new UserLookupResponse(account.id(), account.role());
    }
}
