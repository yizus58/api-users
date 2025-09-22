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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.thymeleaf.spring6.context.webflux.ReactiveDataDriverContextVariable;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.core.codec.DecodingException;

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

        return request.bodyToMono(UserCreateRequest.class)
                .switchIfEmpty(Mono.error(new ServerWebInputException("Request body cannot be empty for created.")))
                .flatMap(userCreateRequest -> {
                    if (userCreateRequest.getUsername() == null &&
                            userCreateRequest.getEmail() == null &&
                            userCreateRequest.getPassword() == null) {
                        return Mono.error(new ServerWebInputException("At least one field must be provided for created."));
                    }

                    var violations = validator.validate(userCreateRequest);
                    if (!violations.isEmpty()) {
                        return createValidationExceptionMono(violations);
                    }
                    return userService.createUser(userCreateRequest)
                            .flatMap(createdUser -> ServerResponse.ok()
                                    .bodyValue(createdUser));

                })
                .onErrorResume(this::handleCreateUserError);
    }

    public Mono<ServerResponse> updateUser(ServerRequest request) {
        String id = request.pathVariable("id");
        log.info("Validating user update request for ID {}", id);

        return request.bodyToMono(UserUpdateRequest.class)
                .switchIfEmpty(Mono.error(new ServerWebInputException("Request body cannot be empty for update.")))
                .flatMap(userUpdateRequest -> {
                    if (userUpdateRequest.getUsername() == null &&
                        userUpdateRequest.getEmail() == null &&
                        userUpdateRequest.getPassword() == null) {
                        return Mono.error(new ServerWebInputException("At least one field must be provided for update."));
                    }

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

    private Mono<ServerResponse> handleCreateUserError(Throwable throwable) {
        return switch (throwable) {
            case InvalidCredentialsException e -> {
                log.warn("Validation error during user creation: {}", e.getMessage());
                yield ServerResponse.badRequest().bodyValue(e.getMessage());
            }
            case WebExchangeBindException e -> {
                log.warn("Binding error during user creation: {}", e.getMessage());
                yield ServerResponse.badRequest().bodyValue(e.getFieldErrors().stream()
                        .map(error -> error.getField() + ": " + error.getDefaultMessage())
                        .collect(Collectors.joining(", ")));
            }
            case DecodingException e -> {
                log.warn("JSON decoding error during user creation: {}", e.getMessage());
                yield ServerResponse.badRequest().bodyValue("JSON decoding error: " + e.getMessage());
            }
            case HttpMessageNotReadableException e -> {
                log.warn("Malformed request body during user creation: {}", e.getMessage());
                yield ServerResponse.badRequest().bodyValue("Malformed request body: " + e.getMessage());
            }
            case ServerWebInputException e -> {
                log.warn("Invalid request input during user creation: {}", e.getReason());
                yield ServerResponse.badRequest().bodyValue(e.getReason());
            }
            case DuplicateEmailException e -> {
                log.warn("Email already in use: {}", e.getMessage());
                yield ServerResponse.status(HttpStatus.CONFLICT).bodyValue(e.getMessage());
            }
            case DuplicateUsernameException e -> {
                log.warn("Username already in use: {}", e.getMessage());
                yield ServerResponse.status(HttpStatus.CONFLICT).bodyValue(e.getMessage());
            }
            default -> {
                log.error("Unexpected throwable type during user creation: {} - {} Stack trace: {}", throwable.getClass().getName(), throwable.getMessage(), throwable);
                yield ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).bodyValue("An unexpected error occurred. Type: " + throwable.getClass().getName() + " - " + throwable.getMessage());
            }
        };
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
            case DecodingException e -> {
                log.warn("JSON decoding error during user update for ID {}: {}", id, e.getMessage());
                yield ServerResponse.badRequest().bodyValue("JSON decoding error: " + e.getMessage());
            }
            case HttpMessageNotReadableException e -> {
                log.warn("Malformed request body during user update for ID {}: {}", id, e.getMessage());
                yield ServerResponse.badRequest().bodyValue("Malformed request body: " + e.getMessage());
            }
            case ServerWebInputException e -> {
                log.warn("Invalid request input during user update for ID {}: {}", id, e.getReason());
                yield ServerResponse.badRequest().bodyValue(e.getReason());
            }
            default -> {
                log.error("Unexpected throwable type during user update for ID {}: {} - {} Stack trace: {}", id, throwable.getClass().getName(), throwable.getMessage(), throwable);
                yield ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).bodyValue("An unexpected error occurred. Type: " + throwable.getClass().getName() + " - " + throwable.getMessage());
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
