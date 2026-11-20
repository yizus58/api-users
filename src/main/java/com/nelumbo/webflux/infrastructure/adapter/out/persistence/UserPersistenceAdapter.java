package com.nelumbo.webflux.infrastructure.adapter.out.persistence;

import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.exception.UserHasMallCentersException;
import com.nelumbo.webflux.domain.model.User;
import com.nelumbo.webflux.infrastructure.adapter.out.persistence.mapper.PersistenceMapper;
import com.nelumbo.webflux.infrastructure.adapter.out.persistence.repository.UserR2dbcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class UserPersistenceAdapter implements UserRepositoryPort {

    private final UserR2dbcRepository repository;
    private final R2dbcEntityTemplate template;

    @Override
    public Flux<User> findAll() {
        return repository.findAll().map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<User> findById(String id) {
        return repository.findById(id).map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<User> findByEmail(String email) {
        return repository.findByEmail(email).map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<User> findByUsername(String username) {
        return repository.findByUsername(username).map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<User> insert(User user) {
        return template.insert(PersistenceMapper.toEntity(user)).map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<User> update(User user) {
        return template.update(PersistenceMapper.toEntity(user)).map(PersistenceMapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(String id) {
        // Only foreign key on users: mall_centers.user_id. A violation means the user still owns mall centers.
        return repository.deleteById(id)
                .onErrorMap(DataIntegrityViolationException.class, e -> new UserHasMallCentersException());
    }
}
