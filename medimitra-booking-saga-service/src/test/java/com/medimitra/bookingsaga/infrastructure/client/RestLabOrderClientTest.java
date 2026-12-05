package com.medimitra.bookingsaga.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.bookingsaga.application.port.ConfirmRejectedException;
import com.medimitra.bookingsaga.application.port.LabOrderBookingDetails;
import com.medimitra.common.core.Money;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Same {@code com.sun.net.httpserver.HttpServer} stub technique as {@code RestSchedulingClientTest}. */
class RestLabOrderClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestLabOrderClient clientFor(int port) {
        return new RestLabOrderClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "lab-order");
    }

    @Test
    void confirmSucceedsWhenLabOrderAccepts() throws IOException {
        UUID labOrderId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/lab-orders/" + labOrderId + "/confirm", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();

        assertDoesNotThrow(() -> clientFor(server.getAddress().getPort()).confirm(labOrderId, UUID.randomUUID()));
    }

    @Test
    void confirmThrowsConfirmRejectedExceptionOnA409() throws IOException {
        UUID labOrderId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/lab-orders/" + labOrderId + "/confirm", exchange -> {
            exchange.sendResponseHeaders(409, -1);
            exchange.close();
        });
        server.start();

        assertThrows(ConfirmRejectedException.class, () -> clientFor(server.getAddress().getPort()).confirm(labOrderId, UUID.randomUUID()));
    }

    @Test
    void releaseForPaymentFailureSucceedsWhenLabOrderAccepts() throws IOException {
        UUID labOrderId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/lab-orders/" + labOrderId + "/payment-failed", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();

        assertDoesNotThrow(() -> clientFor(server.getAddress().getPort()).releaseForPaymentFailure(labOrderId, "PAYMENT_FAILED"));
    }

    @Test
    void findBookingDetailsReturnsThePriceSnapshotAndPreferredMethod() throws IOException {
        UUID labOrderId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/lab-orders/" + labOrderId, exchange -> {
            byte[] body = "{\"priceSnapshotMinor\":8000,\"priceSnapshotCurrency\":\"INR\",\"preferredMethod\":\"UPI\"}".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        Optional<LabOrderBookingDetails> details = clientFor(server.getAddress().getPort()).findBookingDetails(labOrderId);

        assertTrue(details.isPresent());
        assertEquals(new Money(8000, "INR"), details.get().priceSnapshot());
        assertEquals("UPI", details.get().preferredMethod());
    }

    @Test
    void findBookingDetailsReturnsEmptyWhenNoSuchLabOrderExists() throws IOException {
        UUID labOrderId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/lab-orders/" + labOrderId, exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();

        assertFalse(clientFor(server.getAddress().getPort()).findBookingDetails(labOrderId).isPresent());
    }
}
