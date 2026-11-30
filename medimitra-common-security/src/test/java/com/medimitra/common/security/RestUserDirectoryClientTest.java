package com.medimitra.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.contracts.event.UserRole;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class RestUserDirectoryClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestUserDirectoryClient clientFor(int port) {
        return new RestUserDirectoryClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "identity-access");
    }

    @Test
    void returnsTheAccountWhenFoundAndForwardsTheServiceToken() throws IOException {
        UUID userId = UUID.randomUUID();
        AtomicReference<String> capturedAuthHeader = new AtomicReference<>();
        AtomicReference<String> capturedQuery = new AtomicReference<>();

        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/users/by-email", exchange -> {
            capturedAuthHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            capturedQuery.set(exchange.getRequestURI().getQuery());
            byte[] body = ("{\"userId\":\"" + userId + "\",\"role\":\"CAREGIVER\"}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        Optional<UserDirectoryClient.Found> found = clientFor(server.getAddress().getPort()).findByEmail("a@b.com");

        assertTrue(found.isPresent());
        assertEquals(userId, found.get().userId());
        assertEquals(UserRole.CAREGIVER, found.get().role());
        assertEquals("Bearer fake-service-token", capturedAuthHeader.get());
        assertEquals("email=a@b.com", capturedQuery.get());
    }

    @Test
    void returnsEmptyWhenTheAccountDoesNotExist() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/users/by-email", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();

        Optional<UserDirectoryClient.Found> found = clientFor(server.getAddress().getPort()).findByEmail("unknown@b.com");

        assertTrue(found.isEmpty());
    }
}
