package com.medimitra.common.security;

import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Calls Payment's {@code GET /payments/{id}} directly, authenticating with a service-to-service
 * token (section 8.5). 5000ms is the worst case tolerated for this call (1000ms connect + 4000ms
 * read) — fails closed (returns {@code false}, confirming nothing) on a timeout, a non-2xx
 * response or any other error, never on the optimistic assumption that "no answer" means success.
 */
public class RestPaymentVerificationClient implements PaymentVerificationClient {

    private static final String CAPTURED_STATUS = "CAPTURED";

    private record PaymentStatusResponse(UUID bookingId, String status) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestPaymentVerificationClient(
            RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public boolean isCaptured(UUID paymentId, UUID bookingReferenceId) {
        try {
            String token = serviceTokenProvider.acquireToken(audience);
            PaymentStatusResponse response = restClient
                    .get()
                    .uri("/api/v1/payments/{id}", paymentId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(PaymentStatusResponse.class);
            return response != null && CAPTURED_STATUS.equals(response.status()) && bookingReferenceId.equals(response.bookingId());
        } catch (RestClientException e) {
            return false;
        }
    }
}
