package com.medimitra.payment.infrastructure.provider.stripe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.exception.TokenTamperedException;
import com.medimitra.payment.application.port.PaymentIntentRequest;
import com.medimitra.payment.application.port.PaymentProcessor;
import com.medimitra.payment.application.port.PaymentProcessorContractTest;
import com.medimitra.payment.application.port.ProviderRefundRef;
import com.medimitra.payment.application.port.ProviderRefundStatus;
import com.medimitra.payment.application.port.RefundRequest;
import com.medimitra.payment.application.port.RefundResult;
import com.medimitra.payment.application.port.VerifiedWebhookEvent;
import com.medimitra.payment.domain.PaymentMethod;
import com.medimitra.payment.domain.ProviderType;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class StripeAdapterTest extends PaymentProcessorContractTest {

    private static final String WEBHOOK_SECRET = "stripe-webhook-secret";

    private HttpServer server;
    private StripeAdapter adapter;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext(
                "/v1/payment_intents/pi_test123",
                exchange -> respondJson(exchange, "{\"id\":\"pi_test123\",\"amount\":50000,\"currency\":\"eur\",\"status\":\"requires_payment_method\"}"));
        server.createContext(
                "/v1/payment_intents",
                exchange -> respondJson(exchange, "{\"id\":\"pi_test123\",\"amount\":50000,\"currency\":\"eur\",\"status\":\"requires_payment_method\"}"));
        server.createContext("/v1/refunds/re_test123", exchange -> respondJson(exchange, "{\"id\":\"re_test123\",\"status\":\"succeeded\"}"));
        server.createContext("/v1/refunds", exchange -> respondJson(exchange, "{\"id\":\"re_test123\",\"status\":\"pending\"}"));
        server.start();
        adapter = new StripeAdapter(RestClient.builder(), "http://localhost:" + server.getAddress().getPort(), "sk_test_123", WEBHOOK_SECRET);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Override
    protected PaymentProcessor processor() {
        return adapter;
    }

    @Override
    protected PaymentIntentRequest validRequest() {
        return new PaymentIntentRequest("idem-1", new Money(50000, "EUR"), PaymentMethod.CARD, "test");
    }

    @Override
    protected ProviderType expectedProvider() {
        return ProviderType.STRIPE;
    }

    @Test
    void refundReturnsASubmittedRefund() {
        RefundResult result = adapter.refund(new RefundRequest("refund-idem-1", "pi_test123", new Money(50000, "EUR")));

        assertEquals(new ProviderRefundRef(ProviderType.STRIPE, "re_test123"), result.providerRef());
        assertEquals(ProviderRefundStatus.SUBMITTED, result.status());
    }

    @Test
    void fetchRefundStatusReturnsSucceededOnceDone() {
        ProviderRefundStatus status = adapter.fetchRefundStatus(new ProviderRefundRef(ProviderType.STRIPE, "re_test123"));

        assertEquals(ProviderRefundStatus.SUCCEEDED, status);
    }

    @Test
    void verifyAcceptsACorrectlySignedWebhook() throws Exception {
        String rawBody = "{\"id\":\"evt_test123\",\"type\":\"payment_intent.succeeded\",\"data\":{\"object\":{\"id\":\"pi_test123\",\"status\":\"succeeded\",\"amount\":50000}}}";
        String timestamp = "1700000000";
        String signature = "t=" + timestamp + ",v1=" + hmacHex(timestamp + "." + rawBody, WEBHOOK_SECRET);

        VerifiedWebhookEvent event = adapter.verify(rawBody, Map.of("Stripe-Signature", signature));

        assertEquals(ProviderType.STRIPE, event.provider());
        assertEquals("pi_test123", event.providerPaymentId());
        assertEquals("payment_intent.succeeded", event.eventType());
        assertEquals(com.medimitra.payment.application.port.ProviderPaymentStatus.SUCCEEDED, event.status());
        assertEquals(50000, event.amountMinor());
    }

    @Test
    void verifyRejectsATamperedWebhook() {
        String rawBody = "{\"id\":\"evt_test123\",\"type\":\"payment_intent.succeeded\",\"data\":{\"object\":{\"id\":\"pi_test123\"}}}";

        assertThrows(
                TokenTamperedException.class,
                () -> adapter.verify(rawBody, Map.of("Stripe-Signature", "t=1700000000,v1=not-the-right-signature")));
    }

    private static String hmacHex(String signedPayload, String secret) throws NoSuchAlgorithmException, InvalidKeyException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(signedPayload.getBytes(StandardCharsets.UTF_8)));
    }

    private static void respondJson(com.sun.net.httpserver.HttpExchange exchange, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }
}
