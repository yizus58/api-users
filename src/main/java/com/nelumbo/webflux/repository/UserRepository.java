package com.nelumbo.webflux.repository;

import com.nelumbo.webflux.entity.User;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface UserRepository extends R2dbcRepository<User, String> {
    Mono<User> findByEmail(String email);

    Mono<User> findByUsername(String username);
}
