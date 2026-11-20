package com.nelumbo.webflux.application.port.in;

import com.nelumbo.webflux.domain.model.User;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ManageUsersUseCase {
    Flux<User> findAll();

    Mono<UserDetails> findById(String id);

    Mono<User> create(CreateUserCommand command);

    Mono<User> update(String id, UpdateUserCommand command);

    Mono<Void> delete(String id);
}
