package com.nelumbo.webflux.handler;

import com.nelumbo.webflux.dto.request.LoginRequest;
import com.nelumbo.webflux.service.UserService;
import com.nelumbo.webflux.exception.exceptions.UserNotFoundException;
import com.nelumbo.webflux.exception.exceptions.InvalidCredentialsException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class AuthHandler {

    private final UserService userService;
    private final Validator validator;

    public Mono<ServerResponse> login(ServerRequest request) {
        return request.bodyToMono(LoginRequest.class)
                .flatMap(loginRequest -> {
                    var violations = validator.validate(loginRequest);
                    if (!violations.isEmpty()) {
                        return Mono.error(new ConstraintViolationException(violations));
                    }
                    return userService.login(loginRequest)
                            .flatMap(userLoginResponse -> ServerResponse.ok().bodyValue(userLoginResponse))
                            .onErrorResume(UserNotFoundException.class, e ->
                                    ServerResponse.status(HttpStatus.FORBIDDEN).bodyValue(e.getMessage()))
                            .onErrorResume(InvalidCredentialsException.class, e ->
                                    ServerResponse.status(HttpStatus.UNAUTHORIZED).bodyValue(e.getMessage()));
                })
                .onErrorResume(ConstraintViolationException.class, e ->
                        ServerResponse.badRequest().build())
                .switchIfEmpty(ServerResponse.badRequest().build());
    }
}
