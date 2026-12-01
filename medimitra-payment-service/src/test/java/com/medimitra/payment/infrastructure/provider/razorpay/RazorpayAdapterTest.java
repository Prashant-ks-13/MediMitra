package com.medimitra.payment.infrastructure.provider.razorpay;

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

class RazorpayAdapterTest extends PaymentProcessorContractTest {

    private static final String WEBHOOK_SECRET = "razorpay-webhook-secret";

    private HttpServer server;
    private RazorpayAdapter adapter;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/orders/order_test123", exchange -> respondJson(exchange, "{\"id\":\"order_test123\",\"amount\":50000,\"currency\":\"INR\",\"status\":\"created\"}"));
        server.createContext("/v1/orders", exchange -> respondJson(exchange, "{\"id\":\"order_test123\",\"amount\":50000,\"currency\":\"INR\",\"status\":\"created\"}"));
        server.createContext("/v1/payments/pay_test123/refund", exchange -> respondJson(exchange, "{\"id\":\"rfnd_test123\",\"status\":\"pending\"}"));
        server.createContext("/v1/refunds/rfnd_test123", exchange -> respondJson(exchange, "{\"id\":\"rfnd_test123\",\"status\":\"processed\"}"));
        server.start();
        adapter = new RazorpayAdapter(RestClient.builder(), "http://localhost:" + server.getAddress().getPort(), "key-id", "key-secret", WEBHOOK_SECRET);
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
        return new PaymentIntentRequest("idem-1", new Money(50000, "INR"), PaymentMethod.UPI, "test");
    }

    @Override
    protected ProviderType expectedProvider() {
        return ProviderType.RAZORPAY;
    }

    @Test
    void refundReturnsASubmittedRefund() {
        RefundResult result = adapter.refund(new RefundRequest("refund-idem-1", "pay_test123", new Money(50000, "INR")));

        assertEquals(new ProviderRefundRef(ProviderType.RAZORPAY, "rfnd_test123"), result.providerRef());
        assertEquals(ProviderRefundStatus.SUBMITTED, result.status());
    }

    @Test
    void fetchRefundStatusReturnsSucceededOnceProcessed() {
        ProviderRefundStatus status = adapter.fetchRefundStatus(new ProviderRefundRef(ProviderType.RAZORPAY, "rfnd_test123"));

        assertEquals(ProviderRefundStatus.SUCCEEDED, status);
    }

    @Test
    void verifyAcceptsACorrectlySignedWebhook() throws Exception {
        String rawBody = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_test123\",\"status\":\"captured\",\"amount\":50000}}},\"created_at\":1700000000}";
        String signature = hmacHex(rawBody, WEBHOOK_SECRET);

        VerifiedWebhookEvent event = adapter.verify(rawBody, Map.of("X-Razorpay-Signature", signature));

        assertEquals(ProviderType.RAZORPAY, event.provider());
        assertEquals("pay_test123", event.providerPaymentId());
        assertEquals("payment.captured", event.eventType());
        assertEquals(com.medimitra.payment.application.port.ProviderPaymentStatus.SUCCEEDED, event.status());
        assertEquals(50000, event.amountMinor());
    }

    @Test
    void verifyRejectsATamperedWebhook() {
        String rawBody = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_test123\"}}},\"created_at\":1700000000}";

        assertThrows(TokenTamperedException.class, () -> adapter.verify(rawBody, Map.of("X-Razorpay-Signature", "not-the-right-signature")));
    }

    private static String hmacHex(String rawBody, String secret) throws NoSuchAlgorithmException, InvalidKeyException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8)));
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
