package com.nelumbo.webflux.application.port.out;

import com.nelumbo.webflux.domain.model.MallCenter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface MallCenterRepositoryPort {
    Flux<MallCenter> findAll();

    Mono<MallCenter> findById(String id);

    Flux<MallCenter> findByUserId(String userId);

    Mono<MallCenter> insert(MallCenter mallCenter);

    Mono<MallCenter> update(MallCenter mallCenter);

    Mono<Void> deleteById(String id);
}
