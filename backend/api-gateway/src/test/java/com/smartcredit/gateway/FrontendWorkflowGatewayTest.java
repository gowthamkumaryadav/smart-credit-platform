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

/**
 * Verifies Student 3's exact React frontend API workflow through Spring Cloud Gateway.
 * Uses local JDK HttpServer stubs to mock Application Service (port 8081) so this test
 * runs reliably without live PostgreSQL, Kafka, or Student 2's Card Service.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FrontendWorkflowGatewayTest {

    private static HttpServer applicationServiceStub;

    @DynamicPropertySource
    static void registerStubBackend(DynamicPropertyRegistry registry) throws IOException {
        applicationServiceStub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        applicationServiceStub.createContext("/api/applications", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if ("POST".equals(method) && "/api/applications".equals(path)) {
                if (body.contains("\"annualSalary\":0")) {
                    sendJson(exchange, 400, """
                            {"timestamp":"2026-12-31T07:00:00Z","status":400,"error":"Bad Request","message":"Validation failed for one or more fields","path":"/api/applications","validationErrors":{"annualSalary":"Annual salary must be greater than zero"}}
                            """);
                } else {
                    sendJson(exchange, 201, """
                            {"applicationId":"APP-DEMO1234","status":"PROCESSING","message":"Application submitted successfully"}
                            """);
                }
                return;
            }

            if ("GET".equals(method) && path.startsWith("/api/applications/customer/")) {
                sendJson(exchange, 200, """
                        [{"applicationId":"APP-DEMO1234","customerId":101,"customerName":"Demo Customer","email":"demo@example.com","status":"APPROVED","creditScore":500,"cardType":"PLATINUM","creditLimit":40000.00}]
                        """);
                return;
            }

            if ("GET".equals(method) && "/api/applications/APP-DEMO1234".equals(path)) {
                sendJson(exchange, 200, """
                        {"applicationId":"APP-DEMO1234","customerId":101,"customerName":"Demo Customer","email":"demo@example.com","status":"APPROVED","creditScore":500,"cardType":"PLATINUM","creditLimit":40000.00}
                        """);
                return;
            }

            sendJson(exchange, 404, "{\"status\":404,\"error\":\"Not Found\",\"message\":\"Application not found\"}");
        });

        applicationServiceStub.start();

        int appPort = applicationServiceStub.getAddress().getPort();
        registry.add("APPLICATION_SERVICE_URL", () -> "http://127.0.0.1:" + appPort);
        registry.add("CARD_SERVICE_URL", () -> "http://127.0.0.1:18999");
    }

    @AfterAll
    static void tearDown() {
        if (applicationServiceStub != null) {
            applicationServiceStub.stop(0);
        }
    }

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void frontendSubmitAndTrackWorkflow_WorksThroughGatewayWithCors() {
        String frontendPayload = """
                {
                  "firstName": "Demo",
                  "lastName": "Customer",
                  "email": "demo@example.com",
                  "employmentStatus": "EMPLOYED",
                  "annualSalary": 250000,
                  "existingCardCount": 0,
                  "identityDocumentType": "PASSPORT",
                  "identityDocumentNumber": "DEMO12345"
                }
                """;

        webTestClient.post()
                .uri("/api/applications")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(frontendPayload)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173")
                .expectBody()
                .jsonPath("$.applicationId").isEqualTo("APP-DEMO1234")
                .jsonPath("$.status").isEqualTo("PROCESSING");

        webTestClient.get()
                .uri("/api/applications/APP-DEMO1234")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.applicationId").isEqualTo("APP-DEMO1234")
                .jsonPath("$.status").isEqualTo("APPROVED")
                .jsonPath("$.creditScore").isEqualTo(500)
                .jsonPath("$.cardType").isEqualTo("PLATINUM")
                .jsonPath("$.creditLimit").isEqualTo(40000.00)
                .jsonPath("$.identityDocumentNumber").doesNotExist();

        webTestClient.get()
                .uri("/api/applications/customer/demo%40example.com")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].applicationId").isEqualTo("APP-DEMO1234");
    }

    @Test
    void frontendZeroSalarySubmission_Preserves400ValidationErrorThroughGateway() {
        String zeroSalaryPayload = """
                {
                  "firstName": "Demo",
                  "lastName": "Customer",
                  "email": "demo@example.com",
                  "employmentStatus": "EMPLOYED",
                  "annualSalary":0,
                  "existingCardCount": 0,
                  "identityDocumentType": "PASSPORT",
                  "identityDocumentNumber": "DEMO12345"
                }
                """;

        webTestClient.post()
                .uri("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(zeroSalaryPayload)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.validationErrors.annualSalary").isEqualTo("Annual salary must be greater than zero");
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
