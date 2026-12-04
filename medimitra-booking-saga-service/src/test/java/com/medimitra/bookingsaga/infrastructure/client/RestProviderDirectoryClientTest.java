package com.medimitra.bookingsaga.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** Same {@code com.sun.net.httpserver.HttpServer} stub technique as {@code RestPaymentVerificationClientTest} in {@code common-security}. */
class RestProviderDirectoryClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestProviderDirectoryClient clientFor(int port) {
        return new RestProviderDirectoryClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "provider-directory");
    }

    @Test
    void returnsTheDoctorsFeeWhenSet() throws IOException {
        UUID doctorId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/doctors/" + doctorId, exchange -> {
            byte[] body = "{\"consultationFeeMinor\":75000,\"consultationFeeCurrency\":\"INR\"}".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        Optional<Money> fee = clientFor(server.getAddress().getPort()).findConsultationFee(doctorId);

        assertTrue(fee.isPresent());
        assertEquals(new Money(75000, "INR"), fee.get());
    }

    @Test
    void returnsEmptyWhenTheDoctorHasNotSetAFeeYet() throws IOException {
        UUID doctorId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/doctors/" + doctorId, exchange -> {
            byte[] body = "{\"consultationFeeMinor\":null,\"consultationFeeCurrency\":null}".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        assertFalse(clientFor(server.getAddress().getPort()).findConsultationFee(doctorId).isPresent());
    }

    @Test
    void returnsEmptyWhenNoSuchDoctorExists() throws IOException {
        UUID doctorId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/doctors/" + doctorId, exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();

        assertFalse(clientFor(server.getAddress().getPort()).findConsultationFee(doctorId).isPresent());
    }
}
