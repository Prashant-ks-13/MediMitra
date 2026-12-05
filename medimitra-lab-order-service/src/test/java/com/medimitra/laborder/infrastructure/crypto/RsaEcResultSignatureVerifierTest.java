package com.medimitra.laborder.infrastructure.crypto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.common.core.exception.InvalidSignatureException;
import com.medimitra.laborder.application.port.ResultPayload;
import com.medimitra.laborder.application.port.SignedResultPayload;
import com.medimitra.laborder.domain.ResultFlag;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/** Real RSA/EC signing and verification — no mocked crypto, same spirit as the rest of this project's "real mvn, real adapters" testing approach. */
class RsaEcResultSignatureVerifierTest {

    private static final String PAYLOAD_JSON =
            "{\"lines\":[{\"testCode\":\"CBC\",\"value\":13.5,\"unit\":\"g/dL\",\"referenceRange\":\"12.0-15.5\",\"flag\":\"NORMAL\"}]}";

    private final RsaEcResultSignatureVerifier verifier = new RsaEcResultSignatureVerifier();

    @Test
    void verifiesARealRsaSignatureAndParsesThePayload() throws Exception {
        KeyPair keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        SignedResultPayload signedPayload = sign(PAYLOAD_JSON, keyPair.getPrivate(), "SHA256withRSA");

        ResultPayload payload = verifier.verify(signedPayload, keyPair.getPublic());

        assertEquals(1, payload.lines().size());
        assertEquals("CBC", payload.lines().get(0).testCode());
        assertEquals(13.5, payload.lines().get(0).value());
        assertEquals(ResultFlag.NORMAL, payload.lines().get(0).flag());
    }

    @Test
    void verifiesARealEcSignatureAndParsesThePayload() throws Exception {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("EC");
        keyPairGenerator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair keyPair = keyPairGenerator.generateKeyPair();
        SignedResultPayload signedPayload = sign(PAYLOAD_JSON, keyPair.getPrivate(), "SHA256withECDSA");

        ResultPayload payload = verifier.verify(signedPayload, keyPair.getPublic());

        assertEquals(1, payload.lines().size());
        assertEquals("CBC", payload.lines().get(0).testCode());
    }

    @Test
    void rejectsASignatureThatDoesNotMatchTheTamperedPayload() throws Exception {
        KeyPair keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        SignedResultPayload signedPayload = sign(PAYLOAD_JSON, keyPair.getPrivate(), "SHA256withRSA");
        SignedResultPayload tampered = new SignedResultPayload(
                "{\"lines\":[{\"testCode\":\"CBC\",\"value\":999.0,\"unit\":\"g/dL\",\"referenceRange\":\"12.0-15.5\",\"flag\":\"CRITICAL\"}]}",
                signedPayload.signatureBase64());

        assertThrows(InvalidSignatureException.class, () -> verifier.verify(tampered, keyPair.getPublic()));
    }

    @Test
    void rejectsASignatureSignedByADifferentKey() throws Exception {
        KeyPair signingKeyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        KeyPair otherKeyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        SignedResultPayload signedPayload = sign(PAYLOAD_JSON, signingKeyPair.getPrivate(), "SHA256withRSA");

        assertThrows(InvalidSignatureException.class, () -> verifier.verify(signedPayload, otherKeyPair.getPublic()));
    }

    @Test
    void rejectsAnUnsupportedPublicKeyAlgorithm() throws NoSuchAlgorithmException {
        KeyPair dsaKeyPair = KeyPairGenerator.getInstance("DSA").generateKeyPair();
        SignedResultPayload signedPayload = new SignedResultPayload(PAYLOAD_JSON, Base64.getEncoder().encodeToString(new byte[] {1, 2, 3}));

        assertThrows(InvalidSignatureException.class, () -> verifier.verify(signedPayload, dsaKeyPair.getPublic()));
    }

    private static SignedResultPayload sign(String payloadJson, java.security.PrivateKey privateKey, String algorithm) throws Exception {
        Signature signature = Signature.getInstance(algorithm);
        signature.initSign(privateKey);
        signature.update(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signatureBase64 = Base64.getEncoder().encodeToString(signature.sign());
        return new SignedResultPayload(payloadJson, signatureBase64);
    }
}
