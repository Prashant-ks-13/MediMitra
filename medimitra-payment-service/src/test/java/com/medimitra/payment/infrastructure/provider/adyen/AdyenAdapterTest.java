package com.medimitra.payment.infrastructure.provider.adyen;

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
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class AdyenAdapterTest extends PaymentProcessorContractTest {

    private static final String HMAC_KEY_HEX = "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e";
    private static final String MERCHANT_ACCOUNT = "TestMerchant";

    private HttpServer server;
    private AdyenAdapter adapter;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext(
                "/v71/payments/psp_test123/refunds",
                exchange -> respondJson(exchange, "{\"pspReference\":\"psp_refund_test123\",\"status\":\"received\"}"));
        server.createContext(
                "/v71/payments/psp_test123",
                exchange -> respondJson(exchange, "{\"pspReference\":\"psp_test123\",\"resultCode\":\"Authorised\"}"));
        server.createContext(
                "/v71/payments", exchange -> respondJson(exchange, "{\"pspReference\":\"psp_test123\",\"resultCode\":\"Received\"}"));
        server.start();
        adapter = new AdyenAdapter(
                RestClient.builder(), "http://localhost:" + server.getAddress().getPort(), "api-key", MERCHANT_ACCOUNT, HMAC_KEY_HEX);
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
        return ProviderType.ADYEN;
    }

    @Test
    void refundReturnsASubmittedRefund() {
        RefundResult result = adapter.refund(new RefundRequest("refund-idem-1", "psp_test123", new Money(50000, "EUR")));

        assertEquals(new ProviderRefundRef(ProviderType.ADYEN, "psp_refund_test123"), result.providerRef());
        assertEquals(ProviderRefundStatus.SUBMITTED, result.status());
    }

    @Test
    void verifyAcceptsACorrectlySignedNotification() throws Exception {
        String signingString = "psp_test123::TestMerchant:idem-1:50000:EUR:AUTHORISATION:true";
        String signature = hmacBase64(signingString, HMAC_KEY_HEX);
        String rawBody = """
                {"notificationItems":[{"NotificationRequestItem":{
                  "pspReference":"psp_test123","originalReference":"","merchantAccountCode":"TestMerchant",
                  "merchantReference":"idem-1","amount":{"value":50000,"currency":"EUR"},
                  "eventCode":"AUTHORISATION","success":"true",
                  "additionalData":{"hmacSignature":"%s"}
                }}]}
                """.formatted(signature);

        VerifiedWebhookEvent event = adapter.verify(rawBody, Map.of());

        assertEquals(ProviderType.ADYEN, event.provider());
        assertEquals("psp_test123", event.providerPaymentId());
        assertEquals("AUTHORISATION", event.eventType());
        assertEquals(com.medimitra.payment.application.port.ProviderPaymentStatus.SUCCEEDED, event.status());
        assertEquals(50000, event.amountMinor());
    }

    @Test
    void verifyRejectsATamperedNotification() {
        String rawBody = """
                {"notificationItems":[{"NotificationRequestItem":{
                  "pspReference":"psp_test123","originalReference":"","merchantAccountCode":"TestMerchant",
                  "merchantReference":"idem-1","amount":{"value":50000,"currency":"EUR"},
                  "eventCode":"AUTHORISATION","success":"true",
                  "additionalData":{"hmacSignature":"not-the-right-signature"}
                }}]}
                """;

        assertThrows(TokenTamperedException.class, () -> adapter.verify(rawBody, Map.of()));
    }

    private static String hmacBase64(String signingString, String hexKey) throws NoSuchAlgorithmException, InvalidKeyException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(HexFormat.of().parseHex(hexKey), "HmacSHA256"));
        return Base64.getEncoder().encodeToString(mac.doFinal(signingString.getBytes(StandardCharsets.UTF_8)));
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
