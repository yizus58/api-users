package com.nelumbo.webflux.domain.exception;

public class DuplicateUsernameException extends DomainException {
    public DuplicateUsernameException(String username) {
        super("El nombre de usuario " + username + " ya está registrado");
    }
}
