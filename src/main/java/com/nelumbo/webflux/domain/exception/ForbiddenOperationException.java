package com.nelumbo.webflux.domain.exception;

/** The user is authenticated but may not act on this resource. Rendered as 403, like Spring Security's denials. */
public class ForbiddenOperationException extends DomainException {
    public static final String MESSAGE = "No tiene permisos para realizar esta operación.";

    public ForbiddenOperationException() {
        super(MESSAGE);
    }
}
