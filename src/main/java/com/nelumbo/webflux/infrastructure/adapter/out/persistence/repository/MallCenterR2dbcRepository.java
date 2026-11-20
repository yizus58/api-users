package com.nelumbo.webflux.infrastructure.adapter.out.persistence.repository;

import com.nelumbo.webflux.infrastructure.adapter.out.persistence.entity.MallCenterEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;

public interface MallCenterR2dbcRepository extends R2dbcRepository<MallCenterEntity, String> {
    Flux<MallCenterEntity> findByUserId(String userId);
}
