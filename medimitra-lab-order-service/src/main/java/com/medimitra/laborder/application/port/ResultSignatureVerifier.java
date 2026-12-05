package com.medimitra.laborder.application.port;

import java.security.PublicKey;

/**
 * README section 11.10's {@code ResultSignatureVerifier}. {@code publicKey} is decoded by the
 * caller from the lab's {@code resultSigningKey} — this port only verifies and parses, it never
 * fetches or decodes key material itself.
 */
public interface ResultSignatureVerifier {

    /** @throws com.medimitra.common.core.exception.InvalidSignatureException if the signature does not verify against {@code publicKey}. */
    ResultPayload verify(SignedResultPayload signedPayload, PublicKey publicKey);
}
