package com.nelumbo.webflux.application.port.in;

/** {@code password} may be null or empty, in which case the current password is kept. */
public record UpdateUserCommand(String username, String email, String password) {
}
