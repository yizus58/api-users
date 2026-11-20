package com.nelumbo.webflux.domain.exception;

public class UserNotFoundException extends DomainException {
    public static final String MESSAGE = "No se encontro el usuario";

    public UserNotFoundException() {
        super(MESSAGE);
    }
}
