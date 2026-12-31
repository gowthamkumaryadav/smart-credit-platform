package com.smartcredit.card.client;

import com.smartcredit.card.dto.ApplicationCustomerDetails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * HTTP client for retrieving applicant and customer metadata from Application Service.
 */
@Component
public class ApplicationServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ApplicationServiceClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public ApplicationServiceClient(
            RestTemplate restTemplate,
            @Value("${app.application-service.base-url:http://localhost:8081}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public ApplicationCustomerDetails getApplicationDetails(String applicationId) {
        if (applicationId == null || applicationId.isBlank()) {
            throw new IllegalArgumentException("applicationId is required to fetch application details.");
        }

        URI uri = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .pathSegment("api", "applications", applicationId.trim())
                .build()
                .encode()
                .toUri();

        log.info("Fetching application details from Application Service for applicationId={}", applicationId);
        ApplicationCustomerDetails details = restTemplate.getForObject(uri, ApplicationCustomerDetails.class);

        if (details == null || details.getCustomerId() == null
                || details.getCustomerName() == null || details.getCustomerName().isBlank()) {
            throw new IllegalStateException(
                    "Application Service returned incomplete customer details for applicationId=" + applicationId
            );
        }

        return details;
    }
}
