package com.medimitra.bookingsaga.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.bookingsaga.application.port.PaymentOutcome;
import com.medimitra.bookingsaga.domain.BookingType;
import com.medimitra.common.core.Money;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Same {@code com.sun.net.httpserver.HttpServer} stub technique as {@code RestPaymentVerificationClientTest} in {@code common-security}. */
class RestPaymentClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestPaymentClient clientFor(int port) {
        return new RestPaymentClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "payment");
    }

    @Test
    void createPaymentSendsADeterministicIdempotencyKeyAndReturnsTheId() throws IOException {
        UUID appointmentId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        AtomicReference<String> idempotencyKey = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/payments", exchange -> {
            idempotencyKey.set(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes()));
            byte[] body = ("{\"id\":\"" + paymentId + "\"}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(201, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        UUID result =
                clientFor(server.getAddress().getPort()).createPayment(BookingType.APPOINTMENT, appointmentId, new Money(50_000, "INR"), "UPI");

        assertEquals(paymentId, result);
        assertEquals("booking-saga:create-payment:" + appointmentId, idempotencyKey.get());
        assertTrue(requestBody.get().contains("\"bookingType\":\"APPOINTMENT\""));
    }

    @Test
    void fetchStatusMapsCapturedToCaptured() throws IOException {
        assertFetchStatusMapsTo("CAPTURED", PaymentOutcome.CAPTURED);
    }

    @Test
    void fetchStatusMapsFailedToFailed() throws IOException {
        assertFetchStatusMapsTo("FAILED", PaymentOutcome.FAILED);
    }

    @Test
    void fetchStatusMapsPendingToPending() throws IOException {
        assertFetchStatusMapsTo("PENDING", PaymentOutcome.PENDING);
    }

    private void assertFetchStatusMapsTo(String providerStatus, PaymentOutcome expected) throws IOException {
        UUID paymentId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/payments/" + paymentId, exchange -> {
            byte[] body = ("{\"status\":\"" + providerStatus + "\"}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        assertEquals(expected, clientFor(server.getAddress().getPort()).fetchStatus(paymentId));
    }
}
