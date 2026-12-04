package com.medimitra.laborder.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Money;
import com.medimitra.laborder.application.port.LabCatalogueItem;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Same {@code com.sun.net.httpserver.HttpServer} stub technique as {@code RestPaymentVerificationClientTest} in {@code common-security}. */
class RestLabCatalogueClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private RestLabCatalogueClient clientFor(int port) {
        return new RestLabCatalogueClient(RestClient.builder(), "http://localhost:" + port, audience -> "fake-service-token", "provider-directory");
    }

    @Test
    void findCatalogueReturnsEveryItem() throws IOException {
        UUID labId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/lab-tests", exchange -> {
            byte[] body = ("[{\"labId\":\"" + labId + "\",\"code\":\"CBC\",\"name\":\"Complete Blood Count\",\"type\":\"TEST\","
                    + "\"priceAmountMinor\":5000,\"priceCurrency\":\"INR\",\"testCodes\":null,\"discountMinor\":null}]").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        List<LabCatalogueItem> items = clientFor(server.getAddress().getPort()).findCatalogue(labId);

        assertEquals(1, items.size());
        assertEquals(new LabCatalogueItem("CBC", "Complete Blood Count", new Money(5000, "INR")), items.get(0));
    }

    @Test
    void findCatalogueReturnsEmptyWhenTheLabHasNoItems() throws IOException {
        UUID labId = UUID.randomUUID();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/lab-tests", exchange -> {
            byte[] body = "[]".getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        assertTrue(clientFor(server.getAddress().getPort()).findCatalogue(labId).isEmpty());
    }
}
