package com.medimitra.laborder.infrastructure.client;

import com.medimitra.common.security.ServiceTokenProvider;
import com.medimitra.laborder.application.port.LabSigningKeyClient;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Calls Provider Directory's {@code GET /labs/{id}} directly (never its database), authenticating
 * with a service-to-service token (README section 8.5), same shape as {@code RestLabCatalogueClient}.
 */
public class RestLabSigningKeyClient implements LabSigningKeyClient {

    private record LabResponseBody(String resultSigningKey) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestLabSigningKeyClient(RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public Optional<String> findResultSigningKey(UUID labId) {
        String token = serviceTokenProvider.acquireToken(audience);
        LabResponseBody response = restClient
                .get()
                .uri("/api/v1/labs/{id}", labId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(LabResponseBody.class);
        return response == null ? Optional.empty() : Optional.ofNullable(response.resultSigningKey());
    }
}
