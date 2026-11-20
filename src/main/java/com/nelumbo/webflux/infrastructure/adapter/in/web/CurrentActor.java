package com.nelumbo.webflux.infrastructure.adapter.in.web;

import com.nelumbo.webflux.application.port.in.Actor;
import com.nelumbo.webflux.infrastructure.config.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/** The {@link Actor} of a request authenticated by the JWT filter (id and role loaded from the database). */
public final class CurrentActor {

    private CurrentActor() {
    }

    public static Mono<Actor> of(ServerRequest request) {
        return request.principal()
                .filter(Authentication.class::isInstance)
                .map(principal -> ((Authentication) principal).getDetails())
                .filter(AuthenticatedUser.class::isInstance)
                .map(details -> {
                    AuthenticatedUser user = (AuthenticatedUser) details;
                    return new Actor(user.id(), user.role());
                })
                .switchIfEmpty(Mono.error(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)));
    }
}
