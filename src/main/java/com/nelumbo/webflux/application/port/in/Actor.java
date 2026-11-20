package com.nelumbo.webflux.application.port.in;

import com.nelumbo.webflux.domain.model.Role;

/** The authenticated user on whose behalf a use case runs (id and role as stored in the database). */
public record Actor(String id, String role) {

    public boolean isAdmin() {
        return Role.ADMIN.matches(role);
    }

    public boolean is(String userId) {
        return id != null && id.equals(userId);
    }
}
