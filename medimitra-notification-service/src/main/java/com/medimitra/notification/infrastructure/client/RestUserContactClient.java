package com.medimitra.notification.infrastructure.client;

import com.medimitra.common.core.Region;
import com.medimitra.common.security.ServiceTokenProvider;
import com.medimitra.notification.application.port.UserContactClient;
import com.medimitra.notification.domain.Recipient;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Calls Identity &amp; Access's {@code GET /users/{id}} directly (never its database), authenticating with a service-to-service token (README section 8.5), same shape as every other {@code Rest*Client} in this codebase. */
public class RestUserContactClient implements UserContactClient {

    private record UserProfileResponseBody(UUID userId, String email, Region region) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestUserContactClient(RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public Optional<Recipient> findRecipient(UUID userId) {
        String token = serviceTokenProvider.acquireToken(audience);
        try {
            UserProfileResponseBody response = restClient
                    .get()
                    .uri("/api/v1/users/{id}", userId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(UserProfileResponseBody.class);
            if (response == null) {
                return Optional.empty();
            }
            return Optional.of(new Recipient(response.userId(), response.email(), response.region()));
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        }
    }
}
