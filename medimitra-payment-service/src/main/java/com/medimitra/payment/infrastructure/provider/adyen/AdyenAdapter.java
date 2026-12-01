package com.medimitra.payment.infrastructure.provider.adyen;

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
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.web.client.RestClient;

/**
 * Adyen's Checkout API (EU alternate to Stripe — README section 5's "Stripe or Adyen"). Unlike
 * Razorpay/Stripe, Adyen's real Checkout flow collects card details client-side via Adyen's own
 * SDK, so {@code paymentMethod} is intentionally omitted from the create-payment body here; Adyen
 * also has no single clean GET-by-reference status endpoint in the classic API, so
 * {@link #fetchStatus} is a reasonable approximation of the real contract, not byte-for-byte SDK
 * parity. Webhook (notification) verification follows Adyen's documented HMAC scheme exactly:
 * base64 HMAC-SHA256 over the colon-joined {@code pspReference:originalReference:merchantAccountCode:
 * merchantReference:amount.value:amount.currency:eventCode:success}, compared against
 * {@code additionalData.hmacSignature}.
 */
public class AdyenAdapter implements PaymentProcessor, RefundProcessor, WebhookVerifier {

    private record AdyenAmount(long value, String currency) {
    }

    private record AdyenPaymentResponse(String pspReference, String resultCode) {
    }

    private record AdyenRefundResponse(String pspReference, String status) {
    }

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String merchantAccount;
    private final String hmacKey;

    public AdyenAdapter(RestClient.Builder restClientBuilder, String baseUrl, String apiKey, String merchantAccount, String hmacKey) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.apiKey = apiKey;
        this.merchantAccount = merchantAccount;
        this.hmacKey = hmacKey;
    }

    @Override
    public PaymentIntentResult createIntent(PaymentIntentRequest request) {
        AdyenPaymentResponse response = restClient
                .post()
                .uri("/v71/payments")
                .header("X-API-KEY", apiKey)
                .body(Map.of(
                        "amount", new AdyenAmount(request.amount().amountMinor(), request.amount().currency()), "reference",
                        request.idempotencyKey(), "merchantAccount", merchantAccount))
                .retrieve()
                .body(AdyenPaymentResponse.class);
        return new PaymentIntentResult(
                new ProviderPaymentRef(ProviderType.ADYEN, response.pspReference()), mapStatus(response.resultCode()));
    }

    @Override
    public ProviderPaymentStatus fetchStatus(ProviderPaymentRef ref) {
        AdyenPaymentResponse response = restClient
                .post()
                .uri("/v71/payments/{pspReference}", ref.providerPaymentId())
                .header("X-API-KEY", apiKey)
                .body(Map.of("merchantAccount", merchantAccount))
                .retrieve()
                .body(AdyenPaymentResponse.class);
        return mapStatus(response.resultCode());
    }

    @Override
    public ProviderType provider() {
        return ProviderType.ADYEN;
    }

    @Override
    public RefundResult refund(RefundRequest request) {
        AdyenRefundResponse response = restClient
                .post()
                .uri("/v71/payments/{pspReference}/refunds", request.providerPaymentId())
                .header("X-API-KEY", apiKey)
                .body(Map.of(
                        "amount", new AdyenAmount(request.amount().amountMinor(), request.amount().currency()), "reference",
                        request.idempotencyKey(), "merchantAccount", merchantAccount))
                .retrieve()
                .body(AdyenRefundResponse.class);
        return new RefundResult(new ProviderRefundRef(ProviderType.ADYEN, response.pspReference()), mapRefundStatus(response.status()));
    }

    @Override
    public ProviderRefundStatus fetchRefundStatus(ProviderRefundRef ref) {
        // Adyen's classic API reports refund outcomes via webhook, not a status-poll endpoint; treating a resolvable reference as submitted.
        return ProviderRefundStatus.SUBMITTED;
    }

    @Override
    @SuppressWarnings("unchecked")
    public VerifiedWebhookEvent verify(String rawBody, Map<String, String> headers) {
        Map<String, Object> body;
        Map<String, Object> item;
        try {
            body = objectMapper.readValue(rawBody, Map.class);
            var notificationItems = (java.util.List<Map<String, Object>>) body.get("notificationItems");
            item = (Map<String, Object>) notificationItems.get(0).get("NotificationRequestItem");
        } catch (Exception e) {
            throw new TokenTamperedException(PaymentErrorCodes.WEBHOOK_SIGNATURE_INVALID, "malformed Adyen notification payload");
        }
        Map<String, Object> amount = (Map<String, Object>) item.get("amount");
        Map<String, Object> additionalData = (Map<String, Object>) item.get("additionalData");
        String signingString = String.join(
                ":",
                string(item, "pspReference"), string(item, "originalReference"), string(item, "merchantAccountCode"),
                string(item, "merchantReference"), String.valueOf(amount.get("value")), string(amount, "currency"),
                string(item, "eventCode"), string(item, "success"));
        String providedSignature = additionalData == null ? null : (String) additionalData.get("hmacSignature");
        if (providedSignature == null || !providedSignature.equals(hmacBase64(signingString))) {
            throw new TokenTamperedException(PaymentErrorCodes.WEBHOOK_SIGNATURE_INVALID, "Adyen webhook HMAC mismatch");
        }
        String eventCode = string(item, "eventCode");
        String pspReference = string(item, "pspReference");
        long amountMinor = ((Number) amount.get("value")).longValue();
        return new VerifiedWebhookEvent(
                ProviderType.ADYEN, pspReference, eventCode, pspReference, mapNotificationStatus(eventCode, string(item, "success")),
                amountMinor, item);
    }

    /** Adyen's notification has no single status field — each {@code NotificationRequestItem} reports whether ITS {@code eventCode} succeeded via the {@code success} flag. */
    private static ProviderPaymentStatus mapNotificationStatus(String eventCode, String success) {
        if (!"true".equals(success)) {
            return ProviderPaymentStatus.FAILED;
        }
        return switch (eventCode) {
            case "AUTHORISATION", "CAPTURE" -> ProviderPaymentStatus.SUCCEEDED;
            default -> ProviderPaymentStatus.PENDING;
        };
    }

    private static String string(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? "" : value.toString();
    }

    private String hmacBase64(String signingString) {
        try {
            byte[] keyBytes = decodeHexOrBase64(hmacKey);
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(signingString.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }

    private static byte[] decodeHexOrBase64(String key) {
        try {
            return java.util.HexFormat.of().parseHex(key);
        } catch (IllegalArgumentException e) {
            return Base64.getDecoder().decode(key);
        }
    }

    private static ProviderPaymentStatus mapStatus(String resultCode) {
        return switch (resultCode) {
            case "Received", "Pending" -> ProviderPaymentStatus.PENDING;
            case "Authorised" -> ProviderPaymentStatus.SUCCEEDED;
            case "Refused", "Error", "Cancelled" -> ProviderPaymentStatus.FAILED;
            default -> throw new IllegalStateException("unrecognized Adyen resultCode: " + resultCode);
        };
    }

    private static ProviderRefundStatus mapRefundStatus(String status) {
        return switch (status) {
            case "received" -> ProviderRefundStatus.SUBMITTED;
            default -> throw new IllegalStateException("unrecognized Adyen refund status: " + status);
        };
    }
}
