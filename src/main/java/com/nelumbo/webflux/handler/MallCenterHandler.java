package com.nelumbo.webflux.handler;

import com.nelumbo.webflux.dto.request.MallCenterRequest;
import com.nelumbo.webflux.dto.response.MallCenterResponse;
import com.nelumbo.webflux.exception.exceptions.InvalidCredentialsException;
import com.nelumbo.webflux.exception.exceptions.MallCenterNotFoundException;
import com.nelumbo.webflux.exception.exceptions.UserNotFoundException;
import com.nelumbo.webflux.service.MallCenterService;
import jakarta.validation.ConstraintViolation;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import jakarta.validation.Validator;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class MallCenterHandler {

    private static final Logger log = LoggerFactory.getLogger(MallCenterHandler.class);

    private final Validator validator;
    private final MallCenterService mallCenterService;

    public Mono<ServerResponse> getAllMallCenters() {
        return ServerResponse.ok().body(mallCenterService.getAll(), MallCenterResponse.class);
    }

    public Mono<ServerResponse> getIdMallCenters( ServerRequest request) {
        String id = request.pathVariable("id");
        return mallCenterService.getById(id)
                .flatMap(mallCenter -> ServerResponse.ok().bodyValue(mallCenter))
                .onErrorResume(MallCenterNotFoundException.class, e -> {
                    log.warn("MallCenter not found: {}", e.getMessage());
                    return ServerResponse.status(HttpStatus.NOT_FOUND).bodyValue(e.getMessage());
                });
    }

    public Mono<ServerResponse> createMallCenter( ServerRequest request) {
        return request.bodyToMono(MallCenterRequest.class)
                .switchIfEmpty(Mono.error(new ServerWebInputException("Request body cannot be empty for created.")))
                .flatMap(mallCenterRequest -> {
                    Set< ConstraintViolation< MallCenterRequest > > violations = validator.validate(mallCenterRequest);
                    if (!violations.isEmpty()) {
                        String errorMessage = violations.stream()
                                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                                .collect(Collectors.joining(", "));
                        return Mono.error(new InvalidCredentialsException(errorMessage));
                    }
                    return Mono.just(mallCenterRequest);
                })
                .flatMap(mallCenterService::createMallCenter)
                .flatMap(createdMallCenter -> ServerResponse.status(HttpStatus.CREATED).bodyValue(createdMallCenter))
                .onErrorResume(this::handleError);
    }

    public Mono<ServerResponse> updateMallCenter(ServerRequest request) {
        String id = request.pathVariable("id");
        return request.bodyToMono(MallCenterRequest.class)
                .switchIfEmpty(Mono.error(new ServerWebInputException("Request body cannot be empty for update.")))
                .flatMap(mallCenterRequest -> {
                    Set<ConstraintViolation<MallCenterRequest>> violations = validator.validate(mallCenterRequest);
                    if (!violations.isEmpty()) {
                        String errorMessage = violations.stream()
                                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                                .collect(Collectors.joining(", "));
                        return Mono.error(new InvalidCredentialsException(errorMessage));
                    }
                    return Mono.just(mallCenterRequest);
                })
                .flatMap(mallCenterRequest -> mallCenterService.updateMallCenter(id, mallCenterRequest))
                .flatMap(updatedMallCenter -> ServerResponse.ok().bodyValue(updatedMallCenter))
                .onErrorResume(this::handleError);
    }

    public Mono<ServerResponse> deleteMallCenter(ServerRequest request) {
        String id = request.pathVariable("id");
        return mallCenterService.deleteMallCenter(id)
                .then(ServerResponse.noContent().build())
                .onErrorResume(MallCenterNotFoundException.class, e -> {
                    log.warn("MallCenter not found for deletion: {}", e.getMessage());
                    return ServerResponse.status(HttpStatus.NOT_FOUND).bodyValue(e.getMessage());
                });
    }

    private Mono<ServerResponse> handleError(Throwable e) {
        log.warn("Error in mall center operation: {}", e.getMessage());
        if (e instanceof InvalidCredentialsException || e instanceof ServerWebInputException) {
            return ServerResponse.status(HttpStatus.BAD_REQUEST).bodyValue(e.getMessage());
        }
        if (e instanceof MallCenterNotFoundException) {
            return ServerResponse.status(HttpStatus.NOT_FOUND).bodyValue(e.getMessage());
        }
        if (e instanceof UserNotFoundException ) {
            return ServerResponse.status(HttpStatus.NOT_FOUND).bodyValue(e.getMessage());
        }
        return ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR).bodyValue("Internal server error");
    }
}
