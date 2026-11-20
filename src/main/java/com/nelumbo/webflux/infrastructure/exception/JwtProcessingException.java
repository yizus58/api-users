package com.nelumbo.webflux.infrastructure.exception;

import org.springframework.http.HttpStatus;

public class JwtProcessingException extends RuntimeException {

    private final HttpStatus status;

    public JwtProcessingException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public JwtProcessingException(String message, Throwable cause, HttpStatus status) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}