package com.nelumbo.webflux.application.port.in;

import com.nelumbo.webflux.domain.model.User;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ManageUsersUseCase {
    Flux<User> findAll();

    Mono<UserDetails> findById(String id);

    Mono<User> create(CreateUserCommand command);

    Mono<User> update(String id, UpdateUserCommand command);

    /**
     * Deletes a user that owns no mall centers ({@link com.nelumbo.webflux.domain.exception.UserHasMallCentersException}
     * otherwise). The acting user cannot delete itself ({@link com.nelumbo.webflux.domain.exception.SelfDeletionException}).
     */
    Mono<Void> delete(Actor actor, String id);
}
