package com.nelumbo.webflux.application.port.in;

public record CreateUserCommand(String username, String email, String password) {
}
