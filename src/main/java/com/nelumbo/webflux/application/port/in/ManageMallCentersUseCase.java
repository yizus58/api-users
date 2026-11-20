package com.nelumbo.webflux.application.port.in;

import com.nelumbo.webflux.domain.model.MallCenter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ManageMallCentersUseCase {
    Flux<MallCenter> findAll();

    Mono<MallCenter> findById(String id);

    Mono<MallCenter> create(MallCenterCommand command);

    Mono<MallCenter> update(String id, MallCenterCommand command);

    Mono<Void> delete(String id);
}
