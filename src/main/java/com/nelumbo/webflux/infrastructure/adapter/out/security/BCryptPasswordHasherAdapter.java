package com.nelumbo.webflux.infrastructure.adapter.out.security;

import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

/**
 * BCrypt is deliberately slow and CPU bound, so every call runs on the bounded elastic scheduler
 * instead of the Netty event loop.
 */
@Component
public class BCryptPasswordHasherAdapter implements PasswordHasherPort {

    private final PasswordEncoder passwordEncoder;
    /** Hash of a random value, used to spend the same time when there is no stored hash to check. */
    private final String dummyHash;

    public BCryptPasswordHasherAdapter(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Override
    public Mono<String> hash(String rawPassword) {
        return Mono.fromCallable(() -> passwordEncoder.encode(rawPassword))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<Boolean> verify(String rawPassword, String storedHash) {
        return Mono.fromCallable(() -> {
                    if (storedHash == null) {
                        passwordEncoder.matches(rawPassword, dummyHash);
                        return false;
                    }
                    return passwordEncoder.matches(rawPassword, storedHash);
                })
                .subscribeOn(Schedulers.boundedElastic());
    }
}
