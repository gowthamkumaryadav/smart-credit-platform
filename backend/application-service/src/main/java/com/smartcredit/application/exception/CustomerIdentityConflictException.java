package com.smartcredit.application.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when an application submission uses an existing customer email
 * with mismatched identity document details.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class CustomerIdentityConflictException extends RuntimeException {

    public CustomerIdentityConflictException(String message) {
        super(message);
    }
}
