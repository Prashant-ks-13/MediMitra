package com.medimitra.bookingsaga.infrastructure.client;

import com.medimitra.bookingsaga.application.port.PaymentClient;
import com.medimitra.bookingsaga.application.port.PaymentOutcome;
import com.medimitra.bookingsaga.domain.BookingType;
import com.medimitra.common.core.Money;
import com.medimitra.common.security.ServiceTokenProvider;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Calls Payment's {@code POST /payments}/{@code POST /payments/{id}/refund} directly (never its
 * database), authenticating with a service-to-service token (README section 8.5), same shape as
 * {@code RestPaymentVerificationClient} in {@code common-security}. {@code createPayment}'s
 * {@code Idempotency-Key} is deterministic per {@code bookingReferenceId} — not a random value per
 * call — so a retried saga step (crash recovery, or a redelivered Kafka message) replays Payment's
 * original response instead of 409ing on {@code LIVE_PAYMENT_ALREADY_EXISTS}. {@code bookingType}
 * is sent as-is — Payment's own {@code BookingType} enum already models {@code LAB_ORDER} ahead of
 * need (README section 3.3's open/closed note).
 */
public class RestPaymentClient implements PaymentClient {

    private static final String SYSTEM_ERROR_REASON = "SYSTEM_ERROR";

    private record CreatePaymentRequestBody(String bookingType, UUID bookingId, long amountMinor, String currency, String method) {
    }

    private record CreatePaymentResponseBody(UUID id) {
    }

    private record RequestRefundRequestBody(String reason, String reasonRef, Long hoursBeforeVisit) {
    }

    private record PaymentStatusResponseBody(String status) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestPaymentClient(RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public UUID createPayment(BookingType bookingType, UUID bookingReferenceId, Money amount, String method) {
        String token = serviceTokenProvider.acquireToken(audience);
        CreatePaymentResponseBody response = restClient
                .post()
                .uri("/api/v1/payments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("Idempotency-Key", "booking-saga:create-payment:" + bookingReferenceId)
                .body(new CreatePaymentRequestBody(bookingType.name(), bookingReferenceId, amount.amountMinor(), amount.currency(), method))
                .retrieve()
                .body(CreatePaymentResponseBody.class);
        return response.id();
    }

    @Override
    public void refundFull(UUID paymentId, String reasonRef) {
        String token = serviceTokenProvider.acquireToken(audience);
        restClient
                .post()
                .uri("/api/v1/payments/{id}/refund", paymentId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .body(new RequestRefundRequestBody(SYSTEM_ERROR_REASON, reasonRef, null))
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public PaymentOutcome fetchStatus(UUID paymentId) {
        String token = serviceTokenProvider.acquireToken(audience);
        PaymentStatusResponseBody response = restClient
                .get()
                .uri("/api/v1/payments/{id}", paymentId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(PaymentStatusResponseBody.class);
        return switch (response.status()) {
            case "CAPTURED", "PARTIALLY_REFUNDED", "REFUNDED" -> PaymentOutcome.CAPTURED;
            case "FAILED", "EXPIRED", "VOIDED" -> PaymentOutcome.FAILED;
            default -> PaymentOutcome.PENDING;
        };
    }
}
