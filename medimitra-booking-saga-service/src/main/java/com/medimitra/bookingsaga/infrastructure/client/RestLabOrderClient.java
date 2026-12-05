package com.medimitra.bookingsaga.infrastructure.client;

import com.medimitra.bookingsaga.application.port.ConfirmRejectedException;
import com.medimitra.bookingsaga.application.port.LabOrderBookingDetails;
import com.medimitra.bookingsaga.application.port.LabOrderClient;
import com.medimitra.common.core.Money;
import com.medimitra.common.security.ServiceTokenProvider;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Calls Lab Order's {@code POST /lab-orders/{id}/confirm}/{@code .../payment-failed}/
 * {@code GET /lab-orders/{id}} directly (never its database), same shape as
 * {@code RestSchedulingClient}. A 4xx from {@code confirm} (Lab Order's
 * {@code PAYMENT_NOT_VERIFIED} or {@code NOT_BOOKED}) is a real business rejection, translated to
 * {@link ConfirmRejectedException} the same way.
 */
public class RestLabOrderClient implements LabOrderClient {

    private record ConfirmRequestBody(UUID paymentId) {
    }

    private record ReleaseRequestBody(String reason) {
    }

    private record LabOrderResponseBody(long priceSnapshotMinor, String priceSnapshotCurrency, String preferredMethod) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestLabOrderClient(RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public void confirm(UUID labOrderId, UUID paymentId) {
        String token = serviceTokenProvider.acquireToken(audience);
        try {
            restClient
                    .post()
                    .uri("/api/v1/lab-orders/{id}/confirm", labOrderId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .body(new ConfirmRequestBody(paymentId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw new ConfirmRejectedException(labOrderId, paymentId, e);
        }
    }

    @Override
    public void releaseForPaymentFailure(UUID labOrderId, String reason) {
        String token = serviceTokenProvider.acquireToken(audience);
        restClient
                .post()
                .uri("/api/v1/lab-orders/{id}/payment-failed", labOrderId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .body(new ReleaseRequestBody(reason))
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public Optional<LabOrderBookingDetails> findBookingDetails(UUID labOrderId) {
        try {
            String token = serviceTokenProvider.acquireToken(audience);
            LabOrderResponseBody response = restClient
                    .get()
                    .uri("/api/v1/lab-orders/{id}", labOrderId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(LabOrderResponseBody.class);
            if (response == null) {
                return Optional.empty();
            }
            Money priceSnapshot = new Money(response.priceSnapshotMinor(), response.priceSnapshotCurrency());
            return Optional.of(new LabOrderBookingDetails(priceSnapshot, response.preferredMethod()));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }
}
