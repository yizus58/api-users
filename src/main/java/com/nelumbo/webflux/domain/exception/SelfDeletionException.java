package com.nelumbo.webflux.domain.exception;

/** An administrator cannot delete their own account (it could leave the system without an administrator). */
public class SelfDeletionException extends DomainException {
    public static final String MESSAGE = "No puede eliminar su propio usuario";

    public SelfDeletionException() {
        super(MESSAGE);
    }
}
