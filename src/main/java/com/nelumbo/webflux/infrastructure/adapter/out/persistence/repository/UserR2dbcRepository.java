package com.nelumbo.webflux.infrastructure.adapter.out.persistence.repository;

import com.nelumbo.webflux.infrastructure.adapter.out.persistence.entity.UserEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Mono;

public interface UserR2dbcRepository extends R2dbcRepository<UserEntity, String> {
    Mono<UserEntity> findByEmail(String email);

    Mono<UserEntity> findByUsername(String username);
}
