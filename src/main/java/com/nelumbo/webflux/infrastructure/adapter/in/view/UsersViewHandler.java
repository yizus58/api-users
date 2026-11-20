package com.nelumbo.webflux.infrastructure.adapter.in.view;

import com.nelumbo.webflux.application.port.in.ManageUsersUseCase;
import com.nelumbo.webflux.infrastructure.adapter.in.web.mapper.WebMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.thymeleaf.spring6.context.webflux.ReactiveDataDriverContextVariable;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

/** Thymeleaf streaming demo: renders templates/users.html one user every 5 seconds. */
@Component
@RequiredArgsConstructor
public class UsersViewHandler {

    static final Duration DELAY_BETWEEN_USERS = Duration.ofSeconds(5);

    private final ManageUsersUseCase manageUsers;

    public Mono<ServerResponse> render(ServerRequest request) {
        return ServerResponse.ok().render("users", Map.of("users",
                new ReactiveDataDriverContextVariable(manageUsers.findAll()
                        .map(WebMapper::toResponse)
                        .delayElements(DELAY_BETWEEN_USERS), 1)));
    }
}
