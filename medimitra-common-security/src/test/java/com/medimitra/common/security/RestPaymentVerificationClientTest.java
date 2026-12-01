package com.medimitra.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class RestPaymentVerificationClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestPaymentVerificationClient clientFor(int port) {
        return new RestPaymentVerificationClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "payment");
    }

    private void respondWithPayment(UUID paymentId, UUID bookingId, String status) throws IOException {
        AtomicReference<String> unused = new AtomicReference<>();
        server.createContext("/api/v1/payments/" + paymentId, exchange -> {
            unused.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = ("{\"bookingId\":\"" + bookingId + "\",\"status\":\"" + status + "\"}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
    }

    @Test
    void returnsTrueWhenCapturedAndTiedToTheSameBooking() throws IOException {
        UUID paymentId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        respondWithPayment(paymentId, bookingId, "CAPTURED");
        server.start();

        assertTrue(clientFor(server.getAddress().getPort()).isCaptured(paymentId, bookingId));
    }

    @Test
    void returnsFalseWhenNotCaptured() throws IOException {
        UUID paymentId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        respondWithPayment(paymentId, bookingId, "PENDING");
        server.start();

        assertFalse(clientFor(server.getAddress().getPort()).isCaptured(paymentId, bookingId));
    }

    @Test
    void returnsFalseWhenTheBookingDoesNotMatch() throws IOException {
        UUID paymentId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        respondWithPayment(paymentId, bookingId, "CAPTURED");
        server.start();

        assertFalse(clientFor(server.getAddress().getPort()).isCaptured(paymentId, UUID.randomUUID()));
    }

    @Test
    void returnsFalseWhenNoSuchPaymentExists() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/payments", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();

        assertFalse(clientFor(server.getAddress().getPort()).isCaptured(UUID.randomUUID(), UUID.randomUUID()));
    }

    @Test
    void returnsFalseRatherThanThrowingWhenTheCallTimesOut() throws IOException {
        UUID paymentId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/payments/" + paymentId, exchange -> {
            try {
                Thread.sleep(4300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();

        assertFalse(clientFor(server.getAddress().getPort()).isCaptured(paymentId, UUID.randomUUID()));
    }
}
