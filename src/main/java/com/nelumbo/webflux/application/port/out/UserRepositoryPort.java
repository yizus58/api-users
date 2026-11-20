package com.nelumbo.webflux.application.port.out;

import com.nelumbo.webflux.domain.model.User;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UserRepositoryPort {
    Flux<User> findAll();

    Mono<User> findById(String id);

    Mono<User> findByEmail(String email);

    Mono<User> findByUsername(String username);

    /** Inserts a user that does not exist yet. */
    Mono<User> insert(User user);

    /** Updates an existing user (matched by id). */
    Mono<User> update(User user);

    /** @throws com.nelumbo.webflux.domain.exception.UserHasMallCentersException (as an error signal) if mall centers still reference the user */
    Mono<Void> deleteById(String id);
}
