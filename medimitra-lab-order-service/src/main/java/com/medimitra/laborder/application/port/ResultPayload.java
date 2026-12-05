package com.medimitra.laborder.application.port;

import java.util.List;

/** The lab's result payload once its signature has verified — {@link ResultSignatureVerifier#verify} returns this. */
public record ResultPayload(List<ResultPayloadLine> lines) {
}
