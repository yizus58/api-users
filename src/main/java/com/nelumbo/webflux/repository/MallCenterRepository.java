package com.nelumbo.webflux.repository;

import com.nelumbo.webflux.entity.MallCenter;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface MallCenterRepository extends R2dbcRepository< MallCenter, String> {

    Mono<MallCenter> findByName(String name);
    Mono<MallCenter> findByAddress(String address);
    Flux<MallCenter> findByUserId(String userId);
}
