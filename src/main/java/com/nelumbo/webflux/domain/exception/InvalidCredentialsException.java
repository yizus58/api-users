package com.nelumbo.webflux.domain.exception;

/** Login failed. Deliberately the same for an unknown email and for a wrong password. */
public class InvalidCredentialsException extends DomainException {
    public static final String MESSAGE = "Credenciales incorrectas";

    public InvalidCredentialsException() {
        super(MESSAGE);
    }
}
