package com.medimitra.notification.application.port;

import com.medimitra.notification.domain.Recipient;
import java.util.Optional;
import java.util.UUID;

/** Calls Identity &amp; Access's {@code GET /users/{id}} directly (never its database) to resolve a userId to a {@link Recipient}. Empty if the account no longer exists. */
public interface UserContactClient {

    Optional<Recipient> findRecipient(UUID userId);
}
