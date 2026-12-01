package com.medimitra.payment.infrastructure.provider.stripe;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimitra.common.core.exception.TokenTamperedException;
import com.medimitra.payment.PaymentErrorCodes;
import com.medimitra.payment.application.port.PaymentIntentRequest;
import com.medimitra.payment.application.port.PaymentIntentResult;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.ProviderPaymentRef;
import com.medimitra.payment.application.port.ProviderPaymentStatus;
import com.medimitra.payment.application.port.ProviderRefundRef;
import com.medimitra.payment.application.port.ProviderRefundStatus;
import com.medimitra.payment.application.port.RefundProcessor;
import com.medimitra.payment.application.port.RefundRequest;
import com.medimitra.payment.application.port.RefundResult;
import com.medimitra.payment.application.port.VerifiedWebhookEvent;
import com.medimitra.payment.application.port.WebhookVerifier;
import com.medimitra.payment.domain.ProviderType;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Stripe's real PaymentIntents/Refunds REST API (EU/US — README section 5's cards with 3DS2, SEPA
 * debit). {@code Idempotency-Key} is Stripe's own documented idempotency header, used exactly as
 * Stripe specifies. Webhook signature verification follows Stripe's documented scheme exactly:
 * {@code Stripe-Signature: t=<timestamp>,v1=<hex hmac>}, HMAC-SHA256 over {@code "{timestamp}.{rawBody}"}.
 */
public class StripeAdapter implements PaymentProcessor, RefundProcessor, WebhookVerifier {

    private record StripePaymentIntent(String id, long amount, String currency, String status) {
    }

    private record StripeRefund(String id, String status) {
    }

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String secretKey;
    private final String webhookSecret;

    public StripeAdapter(RestClient.Builder restClientBuilder, String baseUrl, String secretKey, String webhookSecret) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.secretKey = secretKey;
        this.webhookSecret = webhookSecret;
    }

    @Override
    public PaymentIntentResult createIntent(PaymentIntentRequest request) {
        String body = "amount=" + request.amount().amountMinor() + "&currency=" + encode(request.amount().currency().toLowerCase())
                + "&payment_method_types[]=card";
        StripePaymentIntent intent = restClient
                .post()
                .uri("/v1/payment_intents")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + secretKey)
                .header("Idempotency-Key", request.idempotencyKey())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .body(StripePaymentIntent.class);
        return new PaymentIntentResult(new ProviderPaymentRef(ProviderType.STRIPE, intent.id()), mapStatus(intent.status()));
    }

    @Override
    public ProviderPaymentStatus fetchStatus(ProviderPaymentRef ref) {
        StripePaymentIntent intent = restClient
                .get()
                .uri("/v1/payment_intents/{id}", ref.providerPaymentId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + secretKey)
                .retrieve()
                .body(StripePaymentIntent.class);
        return mapStatus(intent.status());
    }

    @Override
    public ProviderType provider() {
        return ProviderType.STRIPE;
    }

    @Override
    public RefundResult refund(RefundRequest request) {
        String body = "payment_intent=" + encode(request.providerPaymentId()) + "&amount=" + request.amount().amountMinor();
        StripeRefund refund = restClient
                .post()
                .uri("/v1/refunds")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + secretKey)
                .header("Idempotency-Key", request.idempotencyKey())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .body(StripeRefund.class);
        return new RefundResult(new ProviderRefundRef(ProviderType.STRIPE, refund.id()), mapRefundStatus(refund.status()));
    }

    @Override
    public ProviderRefundStatus fetchRefundStatus(ProviderRefundRef ref) {
        StripeRefund refund = restClient
                .get()
                .uri("/v1/refunds/{id}", ref.providerRefundId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + secretKey)
                .retrieve()
                .body(StripeRefund.class);
        return mapRefundStatus(refund.status());
    }

    @Override
    @SuppressWarnings("unchecked")
    public VerifiedWebhookEvent verify(String rawBody, Map<String, String> headers) {
        String header = headers.get("Stripe-Signature");
        String timestamp = null;
        String v1 = null;
        if (header != null) {
            for (String part : header.split(",")) {
                String[] kv = part.split("=", 2);
                if (kv.length == 2 && kv[0].equals("t")) {
                    timestamp = kv[1];
                } else if (kv.length == 2 && kv[0].equals("v1")) {
                    v1 = kv[1];
                }
            }
        }
        if (timestamp == null || v1 == null || !v1.equalsIgnoreCase(hmacHex(timestamp + "." + rawBody))) {
            throw new TokenTamperedException(PaymentErrorCodes.WEBHOOK_SIGNATURE_INVALID, "Stripe webhook signature mismatch");
        }
        try {
            Map<String, Object> event = objectMapper.readValue(rawBody, Map.class);
            String eventId = (String) event.get("id");
            String eventType = (String) event.get("type");
            Map<String, Object> object = (Map<String, Object>) ((Map<String, Object>) event.get("data")).get("object");
            String paymentIntentId = (String) object.get("id");
            long amountMinor = ((Number) object.get("amount")).longValue();
            return new VerifiedWebhookEvent(
                    ProviderType.STRIPE, eventId, eventType, paymentIntentId, mapStatus((String) object.get("status")), amountMinor,
                    object);
        } catch (Exception e) {
            throw new TokenTamperedException(PaymentErrorCodes.WEBHOOK_SIGNATURE_INVALID, "malformed Stripe webhook payload");
        }
    }

    private String hmacHex(String signedPayload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(signedPayload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static ProviderPaymentStatus mapStatus(String stripeStatus) {
        return switch (stripeStatus) {
            case "requires_payment_method", "requires_confirmation", "requires_action", "processing" -> ProviderPaymentStatus.PENDING;
            case "succeeded" -> ProviderPaymentStatus.SUCCEEDED;
            case "canceled" -> ProviderPaymentStatus.FAILED;
            default -> throw new IllegalStateException("unrecognized Stripe payment_intent status: " + stripeStatus);
        };
    }

    private static ProviderRefundStatus mapRefundStatus(String stripeStatus) {
        return switch (stripeStatus) {
            case "pending" -> ProviderRefundStatus.SUBMITTED;
            case "succeeded" -> ProviderRefundStatus.SUCCEEDED;
            case "failed" -> ProviderRefundStatus.FAILED;
            default -> throw new IllegalStateException("unrecognized Stripe refund status: " + stripeStatus);
        };
    }
}
