package com.nelumbo.webflux.infrastructure.config.security;

/** Stored as the authentication details of every request authenticated with a JWT. */
public record AuthenticatedUser(String id, String username, String role) {
}
