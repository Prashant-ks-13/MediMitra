package com.medimitra.laborder.infrastructure.crypto;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimitra.common.core.exception.InvalidSignatureException;
import com.medimitra.laborder.LabOrderErrorCodes;
import com.medimitra.laborder.application.port.ResultPayload;
import com.medimitra.laborder.application.port.ResultSignatureVerifier;
import com.medimitra.laborder.application.port.SignedResultPayload;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;
import java.util.Map;

/**
 * Real RSA/EC signature verification (no mocked crypto) against a lab's {@code resultSigningKey}
 * — the key's own algorithm (from {@link PublicKey#getAlgorithm()}, decoded by
 * {@code ResultPublishingService} before calling this) picks {@code SHA256withRSA} or
 * {@code SHA256withECDSA}. {@code payloadJson} is parsed only after the signature verifies, never
 * before — section 3.1 zero trust: nothing about the lab's claimed results is read until its
 * signature is proven genuine.
 */
public class RsaEcResultSignatureVerifier implements ResultSignatureVerifier {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public ResultPayload verify(SignedResultPayload signedPayload, PublicKey publicKey) {
        String signatureAlgorithm = switch (publicKey.getAlgorithm()) {
            case "RSA" -> "SHA256withRSA";
            case "EC" -> "SHA256withECDSA";
            default -> throw new InvalidSignatureException(
                    LabOrderErrorCodes.INVALID_RESULT_SIGNATURE, "unsupported public key algorithm " + publicKey.getAlgorithm());
        };
        boolean verified;
        try {
            Signature signature = Signature.getInstance(signatureAlgorithm);
            signature.initVerify(publicKey);
            signature.update(signedPayload.payloadJson().getBytes(StandardCharsets.UTF_8));
            verified = signature.verify(Base64.getDecoder().decode(signedPayload.signatureBase64()));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new InvalidSignatureException(LabOrderErrorCodes.INVALID_RESULT_SIGNATURE, "result signature could not be verified", Map.of());
        }
        if (!verified) {
            throw new InvalidSignatureException(LabOrderErrorCodes.INVALID_RESULT_SIGNATURE, "result signature does not match the lab's signing key");
        }
        try {
            return objectMapper.readValue(signedPayload.payloadJson(), ResultPayload.class);
        } catch (JsonProcessingException e) {
            throw new InvalidSignatureException(LabOrderErrorCodes.INVALID_RESULT_SIGNATURE, "signed payload is not valid result JSON");
        }
    }
}
