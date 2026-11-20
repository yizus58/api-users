package com.nelumbo.webflux.infrastructure.adapter.in.web.handler;

import com.nelumbo.webflux.application.port.in.LoginUseCase;
import com.nelumbo.webflux.infrastructure.adapter.in.web.RequestValidator;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.LoginRequest;
import com.nelumbo.webflux.infrastructure.adapter.in.web.mapper.WebMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

/** Errors are rendered by GlobalExceptionHandler. */
@Component
@RequiredArgsConstructor
public class AuthHandler {

    private final LoginUseCase loginUseCase;
    private final RequestValidator requestValidator;

    public Mono<ServerResponse> login(ServerRequest request) {
        return requestValidator.readValidBody(request, LoginRequest.class, "Request body cannot be empty.")
                .map(WebMapper::toCommand)
                .flatMap(loginUseCase::login)
                .map(WebMapper::toResponse)
                .flatMap(response -> ServerResponse.ok().bodyValue(response));
    }
}
