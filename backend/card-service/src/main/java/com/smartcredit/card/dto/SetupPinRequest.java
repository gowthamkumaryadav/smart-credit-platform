package com.smartcredit.card.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class SetupPinRequest {

    @NotBlank(message = "pin is required")
    @Pattern(regexp = "^\\d{4}$", message = "pin must be exactly 4 numeric digits")
    private String pin;

    public SetupPinRequest() {
    }

    public SetupPinRequest(String pin) {
        this.pin = pin;
    }

    public String getPin() {
        return pin;
    }

    public void setPin(String pin) {
        this.pin = pin;
    }

    @Override
    public String toString() {
        return "SetupPinRequest{pin='[REDACTED]'}";
    }
}
