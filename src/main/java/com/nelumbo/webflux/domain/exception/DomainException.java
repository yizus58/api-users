package com.nelumbo.webflux.domain.exception;

/** Base type for business rule violations. Messages are user-facing (Spanish, as in the API). */
public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
