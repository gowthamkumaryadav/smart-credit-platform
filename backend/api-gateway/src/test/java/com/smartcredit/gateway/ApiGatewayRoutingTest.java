package com.smartcredit.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayRoutingTest {

    private static HttpServer applicationStubServer;
    private static HttpServer cardStubServer;

    @DynamicPropertySource
    static void registerDynamicRoutes(DynamicPropertyRegistry registry) throws IOException {
        applicationStubServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        applicationStubServer.createContext("/api/applications", exchange ->
                respondWithMetadata(exchange, "application-service"));
        applicationStubServer.createContext("/internal/customers", exchange ->
                respondWithMetadata(exchange, "internal-customer-service"));
        applicationStubServer.start();

        cardStubServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        cardStubServer.createContext("/api/cards", exchange ->
                respondWithMetadata(exchange, "card-service"));
        cardStubServer.createContext("/api/v1/cards", exchange ->
                respondWithMetadata(exchange, "card-service-v1"));
        cardStubServer.start();

        int appPort = applicationStubServer.getAddress().getPort();
        int cardPort = cardStubServer.getAddress().getPort();

        registry.add("APPLICATION_SERVICE_URL", () -> "http://127.0.0.1:" + appPort);
        registry.add("CARD_SERVICE_URL", () -> "http://127.0.0.1:" + cardPort);
    }

    @AfterAll
    static void stopStubServers() {
        if (applicationStubServer != null) {
            applicationStubServer.stop(0);
        }
        if (cardStubServer != null) {
            cardStubServer.stop(0);
        }
    }

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void routesApplicationEndpointsPreservingPathAndBody() {
        webTestClient.post()
                .uri("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"firstName\":\"Gowtham\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("application-service")
                .jsonPath("$.method").isEqualTo("POST")
                .jsonPath("$.path").isEqualTo("/api/applications");

        webTestClient.get()
                .uri("/api/applications/APP-1001")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("application-service")
                .jsonPath("$.method").isEqualTo("GET")
                .jsonPath("$.path").isEqualTo("/api/applications/APP-1001");
    }

    @Test
    void routesInternalCustomerVerificationPreservingPath() {
        webTestClient.post()
                .uri("/internal/customers/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"gowtham@example.com\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("internal-customer-service")
                .jsonPath("$.method").isEqualTo("POST")
                .jsonPath("$.path").isEqualTo("/internal/customers/verify");
    }

    @Test
    void routesCardEndpointsPreservingPath() {
        webTestClient.get()
                .uri("/api/cards/APP-1001")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("card-service")
                .jsonPath("$.method").isEqualTo("GET")
                .jsonPath("$.path").isEqualTo("/api/cards/APP-1001");
    }

    @Test
    void routesCardServiceV1EndpointsPreservingPathAndCustomerHeader() {
        String cardId = "11111111-1111-1111-1111-111111111111";

        webTestClient.post()
                .uri("/api/v1/cards/" + cardId + "/activate")
                .header("X-Customer-Id", "101")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"pin\":\"1234\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("card-service-v1")
                .jsonPath("$.method").isEqualTo("POST")
                .jsonPath("$.path").isEqualTo("/api/v1/cards/" + cardId + "/activate")
                .jsonPath("$.customerIdHeader").isEqualTo("101");

        webTestClient.post()
                .uri("/api/v1/cards/" + cardId + "/pin")
                .header("X-Customer-Id", "101")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"pin\":\"5678\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("card-service-v1")
                .jsonPath("$.method").isEqualTo("POST")
                .jsonPath("$.path").isEqualTo("/api/v1/cards/" + cardId + "/pin")
                .jsonPath("$.customerIdHeader").isEqualTo("101");
    }

    @Test
    void unknownPathIsNotRouted() {
        webTestClient.get()
                .uri("/api/unknown/resource")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void corsPreflightAllowedForApprovedOrigins() {
        for (String origin : new String[]{"http://localhost:5173", "http://localhost:3000"}) {
            webTestClient.options()
                    .uri("/api/applications")
                    .header(HttpHeaders.ORIGIN, origin)
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Content-Type")
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin)
                    .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true")
                    .expectHeader().exists(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS);
        }
    }

    @Test
    void corsPreflightRejectedForUnapprovedOrigin() {
        webTestClient.options()
                .uri("/api/applications")
                .header(HttpHeaders.ORIGIN, "http://unapproved.example.com")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    @Test
    void actuatorHealthRemainsAvailable() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    private static void respondWithMetadata(HttpExchange exchange, String serviceName) throws IOException {
        // Consume request body to ensure forwarding completes cleanly
        exchange.getRequestBody().readAllBytes();
        String customerIdHeader = exchange.getRequestHeaders().getFirst("X-Customer-Id");
        String json = "{\"service\":\"" + serviceName
                + "\",\"method\":\"" + exchange.getRequestMethod()
                + "\",\"path\":\"" + exchange.getRequestURI().getPath()
                + "\",\"customerIdHeader\":\"" + (customerIdHeader != null ? customerIdHeader : "") + "\"}";
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
