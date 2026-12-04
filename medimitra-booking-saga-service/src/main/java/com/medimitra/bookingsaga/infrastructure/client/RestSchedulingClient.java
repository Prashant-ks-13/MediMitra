package com.medimitra.bookingsaga.infrastructure.client;

import com.medimitra.bookingsaga.application.port.ConfirmRejectedException;
import com.medimitra.bookingsaga.application.port.SchedulingClient;
import com.medimitra.common.security.ServiceTokenProvider;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Calls Scheduling's {@code POST /appointments/{id}/confirm}/{@code .../payment-failed} directly
 * (never its database). A 4xx from {@code confirm} (Scheduling's {@code PAYMENT_NOT_VERIFIED} or
 * {@code SLOT_TAKEN}) is a real business rejection, translated to {@link ConfirmRejectedException}
 * so the orchestrator can tell it apart from a transient 5xx/timeout, which is left to propagate
 * as-is for Kafka's own redelivery/DLT handling.
 */
public class RestSchedulingClient implements SchedulingClient {

    private record ConfirmRequestBody(UUID paymentId) {
    }

    private record ReleaseRequestBody(String reason) {
    }

    private record AppointmentResponseBody(String preferredMethod) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestSchedulingClient(RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public void confirm(UUID appointmentId, UUID paymentId) {
        String token = serviceTokenProvider.acquireToken(audience);
        try {
            restClient
                    .post()
                    .uri("/api/v1/appointments/{id}/confirm", appointmentId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .body(new ConfirmRequestBody(paymentId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw new ConfirmRejectedException(appointmentId, paymentId, e);
        }
    }

    @Override
    public void releaseForPaymentFailure(UUID appointmentId, String reason) {
        String token = serviceTokenProvider.acquireToken(audience);
        restClient
                .post()
                .uri("/api/v1/appointments/{id}/payment-failed", appointmentId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .body(new ReleaseRequestBody(reason))
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public Optional<String> findPreferredMethod(UUID appointmentId) {
        try {
            String token = serviceTokenProvider.acquireToken(audience);
            AppointmentResponseBody response = restClient
                    .get()
                    .uri("/api/v1/appointments/{id}", appointmentId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(AppointmentResponseBody.class);
            if (response == null || response.preferredMethod() == null || response.preferredMethod().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(response.preferredMethod());
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }
}
