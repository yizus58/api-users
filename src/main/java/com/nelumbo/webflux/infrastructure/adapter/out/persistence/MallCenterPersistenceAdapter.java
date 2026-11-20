package com.nelumbo.webflux.infrastructure.adapter.out.persistence;

import com.nelumbo.webflux.application.port.out.MallCenterRepositoryPort;
import com.nelumbo.webflux.domain.model.MallCenter;
import com.nelumbo.webflux.infrastructure.adapter.out.persistence.mapper.PersistenceMapper;
import com.nelumbo.webflux.infrastructure.adapter.out.persistence.repository.MallCenterR2dbcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class MallCenterPersistenceAdapter implements MallCenterRepositoryPort {

    private final MallCenterR2dbcRepository repository;
    private final R2dbcEntityTemplate template;

    @Override
    public Flux<MallCenter> findAll() {
        return repository.findAll().map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<MallCenter> findById(String id) {
        return repository.findById(id).map(PersistenceMapper::toDomain);
    }

    @Override
    public Flux<MallCenter> findByUserId(String userId) {
        return repository.findByUserId(userId).map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<MallCenter> insert(MallCenter mallCenter) {
        return template.insert(PersistenceMapper.toEntity(mallCenter)).map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<MallCenter> update(MallCenter mallCenter) {
        return template.update(PersistenceMapper.toEntity(mallCenter)).map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(String id) {
        return repository.deleteById(id);
    }
}
