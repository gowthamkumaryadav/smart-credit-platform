package com.smartcredit.card;

import com.smartcredit.card.client.ApplicationServiceClient;
import com.smartcredit.card.dto.ApplicationCustomerDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ApplicationServiceClientTest {

    private MockRestServiceServer mockServer;
    private ApplicationServiceClient client;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        mockServer = MockRestServiceServer.createServer(restTemplate);
        client = new ApplicationServiceClient(restTemplate, "http://localhost:8081");
    }

    @Test
    void getApplicationDetails_parsesApplicationServiceJson() {
        String body = """
                {
                  "applicationId": "APP-7777",
                  "customerId": 101,
                  "customerName": "Priya Sharma",
                  "email": "priya@example.com",
                  "status": "PENDING_APPROVAL",
                  "creditScore": null,
                  "cardType": null,
                  "creditLimit": null
                }
                """;
        mockServer.expect(requestTo("http://localhost:8081/api/applications/APP-7777"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        ApplicationCustomerDetails details = client.getApplicationDetails("APP-7777");

        mockServer.verify();
        assertEquals("APP-7777", details.getApplicationId());
        assertEquals(101L, details.getCustomerId());
        assertEquals("Priya Sharma", details.getCustomerName());
        assertEquals("priya@example.com", details.getEmail());
    }

    @Test
    void getApplicationDetails_missingCustomerName_throwsIllegalState() {
        String body = """
                {
                  "applicationId": "APP-8888",
                  "customerId": 101,
                  "customerName": " "
                }
                """;
        mockServer.expect(requestTo("http://localhost:8081/api/applications/APP-8888"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        assertThrows(IllegalStateException.class, () -> client.getApplicationDetails("APP-8888"));
        mockServer.verify();
    }

    @Test
    void getApplicationDetails_blankApplicationId_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> client.getApplicationDetails("  "));
    }
}
