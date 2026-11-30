package com.medimitra.payment.application.port;

/** README section 10.2. {@code verify} throws {@code TokenTamperedException} when the signature doesn't check out. */
public interface WebhookVerifier {

    VerifiedWebhookEvent verify(String rawBody, java.util.Map<String, String> headers);
}
