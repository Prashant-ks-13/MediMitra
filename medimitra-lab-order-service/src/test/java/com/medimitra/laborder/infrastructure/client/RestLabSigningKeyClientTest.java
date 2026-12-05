package com.medimitra.laborder.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Same {@code com.sun.net.httpserver.HttpServer} stub technique as {@code RestLabCatalogueClientTest}. */
class RestLabSigningKeyClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestLabSigningKeyClient clientFor(int port) {
        return new RestLabSigningKeyClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "provider-directory");
    }

    @Test
    void findResultSigningKeyReturnsTheConfiguredKey() throws IOException {
        UUID labId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/labs/" + labId, exchange -> {
            byte[] body = ("{\"id\":\"" + labId + "\",\"name\":\"Acme Labs\",\"city\":\"Pune\",\"address\":null,\"accreditation\":null,"
                    + "\"homeCollection\":true,\"resultSigningKey\":\"abc123\",\"createdAt\":\"2026-01-01T00:00:00Z\"}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        Optional<String> key = clientFor(server.getAddress().getPort()).findResultSigningKey(labId);

        assertTrue(key.isPresent());
        assertEquals("abc123", key.get());
    }

    @Test
    void findResultSigningKeyReturnsEmptyWhenTheLabHasNoneConfigured() throws IOException {
        UUID labId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/labs/" + labId, exchange -> {
            byte[] body = ("{\"id\":\"" + labId + "\",\"name\":\"Acme Labs\",\"city\":\"Pune\",\"address\":null,\"accreditation\":null,"
                    + "\"homeCollection\":true,\"resultSigningKey\":null,\"createdAt\":\"2026-01-01T00:00:00Z\"}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        Optional<String> key = clientFor(server.getAddress().getPort()).findResultSigningKey(labId);

        assertTrue(key.isEmpty());
    }
}
