package com.nelumbo.webflux.domain.exception;

public class DuplicateEmailException extends DomainException {
    public DuplicateEmailException(String email) {
        super("El email " + email + " ya está registrado");
    }
}
