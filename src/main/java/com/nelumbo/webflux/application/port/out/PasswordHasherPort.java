package com.nelumbo.webflux.application.port.out;

import reactor.core.publisher.Mono;

/** Password hashing. Implementations must not block the calling (event-loop) thread. */
public interface PasswordHasherPort {
    Mono<String> hash(String rawPassword);

    /**
     * Checks a raw password against a stored hash. When {@code storedHash} is null the implementation
     * must still do the same amount of work (against a dummy hash) and return false, so callers can
     * avoid revealing through timing whether an account exists.
     */
    Mono<Boolean> verify(String rawPassword, String storedHash);
}
