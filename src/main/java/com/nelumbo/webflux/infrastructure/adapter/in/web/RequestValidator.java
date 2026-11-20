package com.nelumbo.webflux.infrastructure.adapter.in.web;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.stream.Collectors;

/** Reads and validates request bodies. The only place where Bean Validation is invoked. */
@Component
@RequiredArgsConstructor
public class RequestValidator {

    private final Validator validator;

    /** Reads the body; fails with {@code emptyBodyMessage} if there is none. Does not validate. */
    public <T> Mono<T> readBody(ServerRequest request, Class<T> type, String emptyBodyMessage) {
        return request.bodyToMono(type)
                .switchIfEmpty(Mono.error(() -> new RequestValidationException(emptyBodyMessage)));
    }

    /** Reads and validates the body. */
    public <T> Mono<T> readValidBody(ServerRequest request, Class<T> type, String emptyBodyMessage) {
        return readBody(request, type, emptyBodyMessage).map(this::validate);
    }

    /** Returns the object if valid; otherwise throws with "field: message, field: message" (sorted). */
    public <T> T validate(T body) {
        Set<ConstraintViolation<T>> violations = validator.validate(body);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new RequestValidationException(message);
        }
        return body;
    }
}
