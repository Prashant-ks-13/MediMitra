package com.medimitra.common.security;

import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Calls Patient Profile's {@code GET /patients/{id}/owner} directly, authenticating with a service-to-service token (section 8.5). */
public class RestPatientOwnershipClient implements PatientOwnershipClient {

    private record OwnerResponse(UUID userId) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestPatientOwnershipClient(
            RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public Optional<UUID> findOwnerUserId(UUID patientId) {
        String token = serviceTokenProvider.acquireToken(audience);
        try {
            OwnerResponse response = restClient
                    .get()
                    .uri("/api/v1/patients/{patientId}/owner", patientId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(OwnerResponse.class);
            return response == null ? Optional.empty() : Optional.of(response.userId());
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        }
    }
}
