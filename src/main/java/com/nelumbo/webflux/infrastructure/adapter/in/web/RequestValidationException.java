package com.nelumbo.webflux.infrastructure.adapter.in.web;

/** The request body is missing or invalid. Rendered as 400 with the message as plain text. */
public class RequestValidationException extends RuntimeException {
    public RequestValidationException(String message) {
        super(message);
    }
}
