package com.medimitra.bookingsaga.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.bookingsaga.application.port.ConfirmRejectedException;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Same {@code com.sun.net.httpserver.HttpServer} stub technique as {@code RestPaymentVerificationClientTest} in {@code common-security}. */
class RestSchedulingClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestSchedulingClient clientFor(int port) {
        return new RestSchedulingClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "scheduling");
    }

    @Test
    void confirmSucceedsWhenSchedulingAccepts() throws IOException {
        UUID appointmentId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/appointments/" + appointmentId + "/confirm", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();

        assertDoesNotThrow(() -> clientFor(server.getAddress().getPort()).confirm(appointmentId, UUID.randomUUID()));
    }

    @Test
    void confirmThrowsConfirmRejectedExceptionOnA409() throws IOException {
        UUID appointmentId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/appointments/" + appointmentId + "/confirm", exchange -> {
            exchange.sendResponseHeaders(409, -1);
            exchange.close();
        });
        server.start();

        assertThrows(ConfirmRejectedException.class, () -> clientFor(server.getAddress().getPort()).confirm(appointmentId, UUID.randomUUID()));
    }

    @Test
    void releaseForPaymentFailureSucceedsWhenSchedulingAccepts() throws IOException {
        UUID appointmentId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/appointments/" + appointmentId + "/payment-failed", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();

        assertDoesNotThrow(
                () -> clientFor(server.getAddress().getPort()).releaseForPaymentFailure(appointmentId, "PAYMENT_FAILED"));
    }
}
