package com.nelumbo.webflux.infrastructure.adapter.in.web.handler;

import com.nelumbo.webflux.application.port.in.ManageMallCentersUseCase;
import com.nelumbo.webflux.infrastructure.adapter.in.web.CurrentActor;
import com.nelumbo.webflux.infrastructure.adapter.in.web.RequestValidator;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.MallCenterRequest;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.response.MallCenterResponse;
import com.nelumbo.webflux.infrastructure.adapter.in.web.mapper.WebMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

/** Errors are rendered by GlobalExceptionHandler. */
@Component
@RequiredArgsConstructor
public class MallCenterHandler {

    private final ManageMallCentersUseCase manageMallCenters;
    private final RequestValidator requestValidator;

    public Mono<ServerResponse> getAll(ServerRequest request) {
        return CurrentActor.of(request).flatMap(actor -> ServerResponse.ok()
                .body(manageMallCenters.findAll(actor).map(WebMapper::toResponse), MallCenterResponse.class));
    }

    public Mono<ServerResponse> getById(ServerRequest request) {
        return CurrentActor.of(request)
                .flatMap(actor -> manageMallCenters.findById(actor, request.pathVariable("id")))
                .map(WebMapper::toResponse)
                .flatMap(mallCenter -> ServerResponse.ok().bodyValue(mallCenter));
    }

    public Mono<ServerResponse> create(ServerRequest request) {
        return requestValidator.readValidBody(request, MallCenterRequest.class, "Request body cannot be empty for created.")
                .map(WebMapper::toCommand)
                .zipWith(CurrentActor.of(request))
                .flatMap(t -> manageMallCenters.create(t.getT2(), t.getT1()))
                .map(WebMapper::toResponse)
                .flatMap(mallCenter -> ServerResponse.status(HttpStatus.CREATED).bodyValue(mallCenter));
    }

    public Mono<ServerResponse> update(ServerRequest request) {
        String id = request.pathVariable("id");
        return requestValidator.readValidBody(request, MallCenterRequest.class, "Request body cannot be empty for update.")
                .map(WebMapper::toCommand)
                .zipWith(CurrentActor.of(request))
                .flatMap(t -> manageMallCenters.update(t.getT2(), id, t.getT1()))
                .map(WebMapper::toResponse)
                .flatMap(mallCenter -> ServerResponse.ok().bodyValue(mallCenter));
    }

    public Mono<ServerResponse> delete(ServerRequest request) {
        return CurrentActor.of(request)
                .flatMap(actor -> manageMallCenters.delete(actor, request.pathVariable("id")))
                .then(ServerResponse.noContent().build());
    }
}
