package com.medimitra.common.security;

import com.medimitra.common.contracts.event.UserRole;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Calls Identity &amp; Access's {@code GET /users/by-email} directly, authenticating with a service-to-service token (section 8.5). */
public class RestUserDirectoryClient implements UserDirectoryClient {

    private record LookupResponse(UUID userId, UserRole role) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestUserDirectoryClient(
            RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public Optional<Found> findByEmail(String email) {
        String token = serviceTokenProvider.acquireToken(audience);
        try {
            LookupResponse response = restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder.path("/api/v1/users/by-email").queryParam("email", email).build())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(LookupResponse.class);
            return response == null ? Optional.empty() : Optional.of(new Found(response.userId(), response.role()));
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        }
    }
}
