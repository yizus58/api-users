package com.nelumbo.webflux.infrastructure.adapter.in.web.handler;

import com.nelumbo.webflux.application.port.in.ManageUsersUseCase;
import com.nelumbo.webflux.infrastructure.adapter.in.web.RequestValidationException;
import com.nelumbo.webflux.infrastructure.adapter.in.web.CurrentActor;
import com.nelumbo.webflux.infrastructure.adapter.in.web.RequestValidator;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.UserCreateRequest;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.UserUpdateRequest;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.response.UserResponse;
import com.nelumbo.webflux.infrastructure.adapter.in.web.mapper.WebMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

/** Errors are rendered by GlobalExceptionHandler. */
@Component
@RequiredArgsConstructor
public class UserHandler {

    private final ManageUsersUseCase manageUsers;
    private final RequestValidator requestValidator;

    public Mono<ServerResponse> getAll(ServerRequest request) {
        return ServerResponse.ok().body(manageUsers.findAll().map(WebMapper::toResponse), UserResponse.class);
    }

    public Mono<ServerResponse> getById(ServerRequest request) {
        return manageUsers.findById(request.pathVariable("id"))
                .map(WebMapper::toResponse)
                .flatMap(user -> ServerResponse.ok().bodyValue(user));
    }

    /** Responds 200 (not 201), as it always did. */
    public Mono<ServerResponse> create(ServerRequest request) {
        return requestValidator.readValidBody(request, UserCreateRequest.class, "Request body cannot be empty for created.")
                .map(WebMapper::toCommand)
                .flatMap(manageUsers::create)
                .map(WebMapper::toResponse)
                .flatMap(user -> ServerResponse.ok().bodyValue(user));
    }

    public Mono<ServerResponse> update(ServerRequest request) {
        String id = request.pathVariable("id");
        return requestValidator.readBody(request, UserUpdateRequest.class, "Request body cannot be empty for update.")
                .map(body -> {
                    if (body.getUsername() == null && body.getEmail() == null && body.getPassword() == null) {
                        throw new RequestValidationException("At least one field must be provided for update.");
                    }
                    return requestValidator.validate(body);
                })
                .map(WebMapper::toCommand)
                .flatMap(command -> manageUsers.update(id, command))
                .map(WebMapper::toResponse)
                .flatMap(user -> ServerResponse.ok().bodyValue(user));
    }

    public Mono<ServerResponse> delete(ServerRequest request) {
        return CurrentActor.of(request)
                .flatMap(actor -> manageUsers.delete(actor, request.pathVariable("id")))
                .then(ServerResponse.noContent().build());
    }
}
