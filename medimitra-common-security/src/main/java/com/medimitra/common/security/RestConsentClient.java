package com.medimitra.common.security;

import com.medimitra.common.core.UserId;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

/**
 * Calls Consent &amp; Access's {@code /access/check} directly, authenticating with a
 * service-to-service token (section 8.5) — Consent &amp; Access's own {@code SecurityConfig}
 * requires a valid token on every endpoint, including this one.
 */
public class RestConsentClient implements ConsentClient {

    private record AccessCheckResponse(boolean allowed) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestConsentClient(RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public boolean isAllowed(UserId actor, UUID patientId, String action) {
        String token = serviceTokenProvider.acquireToken(audience);
        AccessCheckResponse response = restClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/access/check")
                        .queryParam("actorId", actor.value())
                        .queryParam("patientId", patientId)
                        .queryParam("action", action)
                        .build())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(AccessCheckResponse.class);
        return response != null && response.allowed();
    }
}
