package com.medimitra.laborder.application.port;

import java.util.Optional;
import java.util.UUID;

/** Fetches a lab's {@code resultSigningKey} (base64 X.509 {@code SubjectPublicKeyInfo} DER) from Provider Directory. Empty if the lab has none configured. */
public interface LabSigningKeyClient {

    Optional<String> findResultSigningKey(UUID labId);
}
