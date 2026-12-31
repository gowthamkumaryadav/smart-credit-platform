package com.smartcredit.card.exception;

public class UnauthorizedCardAccessException extends RuntimeException {

    public UnauthorizedCardAccessException(String message) {
        super(message);
    }
}
