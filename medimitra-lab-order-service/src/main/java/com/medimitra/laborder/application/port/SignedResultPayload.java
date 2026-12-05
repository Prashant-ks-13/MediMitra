package com.medimitra.laborder.application.port;

/**
 * {@code payloadJson} is the exact canonical bytes the lab signed — never re-serialized before
 * verification, or a byte-for-byte mismatch would make every signature fail. {@code signatureBase64}
 * is the signature over {@code payloadJson.getBytes(UTF_8)}.
 */
public record SignedResultPayload(String payloadJson, String signatureBase64) {
}
