package com.nelumbo.webflux.handler;

import com.nelumbo.webflux.dto.request.UserCreateRequest;
import com.nelumbo.webflux.dto.request.UserUpdateRequest;
import com.nelumbo.webflux.dto.response.UserResponse;
import com.nelumbo.webflux.exception.exceptions.DuplicateEmailException;
import com.nelumbo.webflux.exception.exceptions.DuplicateUsernameException;
import com.nelumbo.webflux.service.UserService;
import com.nelumbo.webflux.exception.exceptions.UserNotFoundException;
import com.nelumbo.webflux.exception.exceptions.InvalidCredentialsException;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.thymeleaf.spring6.context.webflux.ReactiveDataDriverContextVariable;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class UserHandler {

    private static final Logger log = LoggerFactory.getLogger(UserHandler.class);

    private final UserService userService;
    private final Validator validator;

    public Mono<ServerResponse> getAllUsers() {
        return ServerResponse.ok().body(userService.getAll(), UserResponse.class);
    }

    public Mono<ServerResponse> getAllUsersReactive(ServerRequest request) {
        return ServerResponse.ok().render("users", Map.of("users",
                new ReactiveDataDriverContextVariable(userService.getAll()
                        .delayElements(Duration.ofSeconds(5)), 1)));
    }

    public Mono<ServerResponse> getUserId(ServerRequest request) {
        String id = request.pathVariable("id");
        return userService.getById(id)
                .flatMap(user -> ServerResponse.ok().bodyValue(user))
                .onErrorResume(UserNotFoundException.class, e -> {
                    log.warn("User not found: {}", e.getMessage());
                    return ServerResponse.status(HttpStatus.NOT_FOUND).bodyValue(e.getMessage());
                });
    }

    public Mono<ServerResponse> createUser(ServerRequest request) {
        Mono<UserCreateRequest> userRequestMono = request.bodyToMono(UserCreateRequest.class);

        return userRequestMono.flatMap(user -> {
            var violations = validator.validate(user);
            if (!violations.isEmpty()) {
                return createValidationExceptionMono(violations);
            }
            return userService.createUser(user)
                    .flatMap(createdUser -> ServerResponse.ok()
                            .bodyValue(createdUser));
        })
        .onErrorResume(InvalidCredentialsException.class, e -> {
            log.warn("Validation error during user creation: {}", e.getMessage());
            return ServerResponse.badRequest().bodyValue(e.getMessage());
        })
        .onErrorResume(WebExchangeBindException.class, e ->
                ServerResponse.badRequest().bodyValue(e.getFieldErrors().stream()
                        .map(error -> error.getField() + ": " + error.getDefaultMessage())
                        .collect(Collectors.joining(", "))));
    }

    public Mono<ServerResponse> updateUser(ServerRequest request) {
        String id = request.pathVariable("id");
        Mono<UserUpdateRequest> userRequestMono = request.bodyToMono(UserUpdateRequest.class);

        return userRequestMono.flatMap(userUpdateRequest -> {
            var violations = validator.validate(userUpdateRequest);
            if (!violations.isEmpty()) {
                return createValidationExceptionMono(violations);
            }

            return userService.updateUser(id, userUpdateRequest)
                    .flatMap(updatedUser -> ServerResponse.ok().bodyValue(updatedUser));
        })
        .onErrorResume(throwable -> handleUpdateUserError(throwable, id));
    }

    public Mono<ServerResponse> deleteUser(ServerRequest request) {
        String id = request.pathVariable("id");
        return userService.deleteUser(id)
                .then(ServerResponse.noContent().build())
                .onErrorResume(UserNotFoundException.class, e -> {
                    log.warn("User not found for deletion: {}", e.getMessage());
                    return ServerResponse.status(HttpStatus.NOT_FOUND).bodyValue(e.getMessage());
                });
    }

    private Mono<ServerResponse> handleUpdateUserError(Throwable throwable, String id) {
        return switch (throwable) {
            case UserNotFoundException e -> {
                log.warn("User not found: {}", e.getMessage());
                yield ServerResponse.status(HttpStatus.NOT_FOUND).bodyValue(e.getMessage());
            }
            case DuplicateEmailException e -> {
                log.warn("Email already in use: {}", e.getMessage());
                yield ServerResponse.status(HttpStatus.CONFLICT).bodyValue(e.getMessage());
            }
            case DuplicateUsernameException e -> {
                log.warn("Username already in use: {}", e.getMessage());
                yield ServerResponse.status(HttpStatus.CONFLICT).bodyValue(e.getMessage());
            }
            case InvalidCredentialsException e -> {
                log.warn("Validation error during user update: {}", e.getMessage());
                yield ServerResponse.badRequest().bodyValue(e.getMessage());
            }
            case WebExchangeBindException e -> {
                log.warn("Binding error during user update: {}", e.getMessage());
                yield ServerResponse.badRequest().bodyValue(e.getFieldErrors().stream()
                        .map(error -> error.getField() + ": " + error.getDefaultMessage())
                        .collect(Collectors.joining(", ")));
            }
            default -> {
                log.error("Unhandled error during user update for ID {}: {}", id, throwable.getMessage(), throwable);
                yield ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).bodyValue("An unexpected error occurred.");
            }
        };
    }

    private Mono<ServerResponse> createValidationExceptionMono(Set<? extends ConstraintViolation<?>> violations) {
        String errorMessage = violations.stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining(", "));
        return Mono.error(new InvalidCredentialsException(errorMessage));
    }
}
