package com.nelumbo.webflux.application.port.in;

import com.nelumbo.webflux.domain.model.MallCenter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Mall centers belong to a user. An ADMIN manages all of them; any other user only sees and changes
 * its own, and cannot create one for, or hand one over to, somebody else
 * ({@link com.nelumbo.webflux.domain.exception.ForbiddenOperationException}).
 */
public interface ManageMallCentersUseCase {
    Flux<MallCenter> findAll(Actor actor);

    Mono<MallCenter> findById(Actor actor, String id);

    Mono<MallCenter> create(Actor actor, MallCenterCommand command);

    Mono<MallCenter> update(Actor actor, String id, MallCenterCommand command);

    Mono<Void> delete(Actor actor, String id);
}
