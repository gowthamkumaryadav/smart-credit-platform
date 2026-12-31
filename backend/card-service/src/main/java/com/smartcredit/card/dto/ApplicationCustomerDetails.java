package com.smartcredit.card.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Subset of application-service's ApplicationDetailsResponse needed for virtual card issuance.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApplicationCustomerDetails {

    private String applicationId;
    private Long customerId;
    private String customerName;
    private String email;
    private String status;

    public ApplicationCustomerDetails() {
    }

    public ApplicationCustomerDetails(String applicationId, Long customerId, String customerName, String email, String status) {
        this.applicationId = applicationId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.email = email;
        this.status = status;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
