package com.medimitra.notification.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.notification.domain.Recipient;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Same {@code com.sun.net.httpserver.HttpServer} stub technique as every other {@code Rest*Client} test in this codebase. */
class RestUserContactClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestUserContactClient clientFor(int port) {
        return new RestUserContactClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "identity-access");
    }

    @Test
    void findRecipientReturnsTheResolvedEmailAndRegion() throws IOException {
        UUID userId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/users/" + userId, exchange -> {
            byte[] body = ("{\"userId\":\"" + userId + "\",\"email\":\"patient@example.com\",\"role\":\"PATIENT\",\"region\":\"IN\","
                    + "\"createdAt\":\"2026-01-01T00:00:00Z\"}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        Optional<Recipient> recipient = clientFor(server.getAddress().getPort()).findRecipient(userId);

        assertTrue(recipient.isPresent());
        assertEquals(userId, recipient.get().userId());
        assertEquals("patient@example.com", recipient.get().email());
    }

    @Test
    void findRecipientReturnsEmptyWhenNoSuchAccountExists() throws IOException {
        UUID userId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/users/" + userId, exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();

        assertFalse(clientFor(server.getAddress().getPort()).findRecipient(userId).isPresent());
    }
}
