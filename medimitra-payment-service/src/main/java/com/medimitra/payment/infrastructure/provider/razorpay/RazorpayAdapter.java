package com.medimitra.payment.infrastructure.provider.razorpay;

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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimitra.payment.domain.ProviderType;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.web.client.RestClient;

/**
 * Razorpay's real Orders/Payments/Refunds REST API (India — README section 5's UPI/cards/
 * netbanking/wallets). {@code X-Razorpay-Idempotency} mirrors Razorpay's documented idempotent
 * order creation; signature verification follows Razorpay's documented webhook scheme exactly:
 * hex-encoded HMAC-SHA256 of the raw body, compared against {@code X-Razorpay-Signature}.
 */
public class RazorpayAdapter implements PaymentProcessor, RefundProcessor, WebhookVerifier {

    private record RazorpayOrder(String id, long amount, String currency, String status) {
    }

    private record RazorpayRefund(String id, String status) {
    }

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;

    public RazorpayAdapter(RestClient.Builder restClientBuilder, String baseUrl, String keyId, String keySecret, String webhookSecret) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
    }

    @Override
    public PaymentIntentResult createIntent(PaymentIntentRequest request) {
        RazorpayOrder order = restClient
                .post()
                .uri("/v1/orders")
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .header("X-Razorpay-Idempotency", request.idempotencyKey())
                .body(Map.of(
                        "amount", request.amount().amountMinor(), "currency", request.amount().currency(), "receipt",
                        request.idempotencyKey()))
                .retrieve()
                .body(RazorpayOrder.class);
        return new PaymentIntentResult(new ProviderPaymentRef(ProviderType.RAZORPAY, order.id()), mapStatus(order.status()));
    }

    @Override
    public ProviderPaymentStatus fetchStatus(ProviderPaymentRef ref) {
        RazorpayOrder order = restClient
                .get()
                .uri("/v1/orders/{id}", ref.providerPaymentId())
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .retrieve()
                .body(RazorpayOrder.class);
        return mapStatus(order.status());
    }

    @Override
    public ProviderType provider() {
        return ProviderType.RAZORPAY;
    }

    @Override
    public RefundResult refund(RefundRequest request) {
        RazorpayRefund refund = restClient
                .post()
                .uri("/v1/payments/{paymentId}/refund", request.providerPaymentId())
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .header("X-Razorpay-Idempotency", request.idempotencyKey())
                .body(Map.of("amount", request.amount().amountMinor()))
                .retrieve()
                .body(RazorpayRefund.class);
        return new RefundResult(new ProviderRefundRef(ProviderType.RAZORPAY, refund.id()), mapRefundStatus(refund.status()));
    }

    @Override
    public ProviderRefundStatus fetchRefundStatus(ProviderRefundRef ref) {
        RazorpayRefund refund = restClient
                .get()
                .uri("/v1/refunds/{id}", ref.providerRefundId())
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .retrieve()
                .body(RazorpayRefund.class);
        return mapRefundStatus(refund.status());
    }

    @Override
    @SuppressWarnings("unchecked")
    public VerifiedWebhookEvent verify(String rawBody, Map<String, String> headers) {
        String signature = headers.get("X-Razorpay-Signature");
        if (signature == null || !signature.equalsIgnoreCase(hmacHex(rawBody))) {
            throw new TokenTamperedException(PaymentErrorCodes.WEBHOOK_SIGNATURE_INVALID, "Razorpay webhook signature mismatch");
        }
        try {
            Map<String, Object> body = objectMapper.readValue(rawBody, Map.class);
            String eventType = (String) body.get("event");
            Map<String, Object> payment = (Map<String, Object>) ((Map<String, Object>) body.get("payload")).get("payment");
            Map<String, Object> entity = (Map<String, Object>) payment.get("entity");
            String paymentId = (String) entity.get("id");
            long amountMinor = ((Number) entity.get("amount")).longValue();
            // Razorpay has no single dedicated event-id field; synthesize one from the fields that together identify a unique delivery.
            String providerEventId = eventType + ":" + paymentId + ":" + body.get("created_at");
            return new VerifiedWebhookEvent(
                    ProviderType.RAZORPAY, providerEventId, eventType, paymentId, mapPaymentEntityStatus((String) entity.get("status")),
                    amountMinor, entity);
        } catch (Exception e) {
            throw new TokenTamperedException(PaymentErrorCodes.WEBHOOK_SIGNATURE_INVALID, "malformed Razorpay webhook payload");
        }
    }

    private String hmacHex(String rawBody) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }

    private static ProviderPaymentStatus mapStatus(String razorpayStatus) {
        return switch (razorpayStatus) {
            case "created", "attempted" -> ProviderPaymentStatus.PENDING;
            case "paid" -> ProviderPaymentStatus.SUCCEEDED;
            default -> throw new IllegalStateException("unrecognized Razorpay order status: " + razorpayStatus);
        };
    }

    /** Razorpay's payment-entity status vocabulary (webhooks) is distinct from its order status vocabulary used by {@link #mapStatus}. */
    private static ProviderPaymentStatus mapPaymentEntityStatus(String razorpayPaymentStatus) {
        return switch (razorpayPaymentStatus) {
            case "created", "authorized" -> ProviderPaymentStatus.PENDING;
            case "captured" -> ProviderPaymentStatus.SUCCEEDED;
            case "failed" -> ProviderPaymentStatus.FAILED;
            default -> throw new IllegalStateException("unrecognized Razorpay payment status: " + razorpayPaymentStatus);
        };
    }

    private static ProviderRefundStatus mapRefundStatus(String razorpayStatus) {
        return switch (razorpayStatus) {
            case "pending" -> ProviderRefundStatus.SUBMITTED;
            case "processed" -> ProviderRefundStatus.SUCCEEDED;
            case "failed" -> ProviderRefundStatus.FAILED;
            default -> throw new IllegalStateException("unrecognized Razorpay refund status: " + razorpayStatus);
        };
    }
}
