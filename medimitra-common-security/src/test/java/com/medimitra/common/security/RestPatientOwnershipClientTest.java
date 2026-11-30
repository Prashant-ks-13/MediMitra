package com.medimitra.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

class RestPatientOwnershipClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestPatientOwnershipClient clientFor(int port) {
        return new RestPatientOwnershipClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "patient-profile");
    }

    @Test
    void returnsTheOwnerUserIdAndForwardsTheServiceToken() throws IOException {
        UUID patientId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AtomicReference<String> capturedAuthHeader = new AtomicReference<>();

        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/patients/" + patientId + "/owner", exchange -> {
            capturedAuthHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = ("{\"userId\":\"" + userId + "\"}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        Optional<UUID> found = clientFor(server.getAddress().getPort()).findOwnerUserId(patientId);

        assertTrue(found.isPresent());
        assertEquals(userId, found.get());
        assertEquals("Bearer fake-service-token", capturedAuthHeader.get());
    }

    @Test
    void returnsEmptyWhenThePatientDoesNotExist() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/patients", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();

        Optional<UUID> found = clientFor(server.getAddress().getPort()).findOwnerUserId(UUID.randomUUID());

        assertTrue(found.isEmpty());
    }
}
