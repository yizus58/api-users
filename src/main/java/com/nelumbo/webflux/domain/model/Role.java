package com.nelumbo.webflux.domain.model;

/**
 * Roles stored in {@code users.role} (VARCHAR). Only these two values are ever written by the
 * application: the seeded administrator gets {@code ADMIN} and every user created through the API
 * gets {@code SOCIO}.
 */
public enum Role {
    ADMIN,
    SOCIO;

    public boolean matches(String value) {
        return name().equals(value);
    }
}
