package com.nelumbo.webflux.application.port.in;

public record LoginCommand(String email, String password) {
}
