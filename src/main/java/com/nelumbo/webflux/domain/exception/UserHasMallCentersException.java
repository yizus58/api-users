package com.nelumbo.webflux.domain.exception;

/** A user that still owns mall centers is not deleted: they must be reassigned or deleted first (409). */
public class UserHasMallCentersException extends DomainException {
    public static final String MESSAGE =
            "El usuario tiene centros comerciales asociados; reasígnelos o elimínelos antes de eliminar el usuario";

    public UserHasMallCentersException() {
        super(MESSAGE);
    }
}
