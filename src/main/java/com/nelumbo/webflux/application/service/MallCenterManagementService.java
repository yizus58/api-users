package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.Actor;
import com.nelumbo.webflux.application.port.in.MallCenterCommand;
import com.nelumbo.webflux.application.port.in.ManageMallCentersUseCase;
import com.nelumbo.webflux.application.port.out.MallCenterRepositoryPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.exception.ForbiddenOperationException;
import com.nelumbo.webflux.domain.exception.MallCenterNotFoundException;
import com.nelumbo.webflux.domain.exception.UserNotFoundException;
import com.nelumbo.webflux.domain.model.MallCenter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class MallCenterManagementService implements ManageMallCentersUseCase {

    private final MallCenterRepositoryPort mallCenterRepository;
    private final UserRepositoryPort userRepository;

    public MallCenterManagementService(MallCenterRepositoryPort mallCenterRepository,
                                       UserRepositoryPort userRepository) {
        this.mallCenterRepository = mallCenterRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Flux<MallCenter> findAll(Actor actor) {
        return actor.isAdmin() ? mallCenterRepository.findAll() : mallCenterRepository.findByUserId(actor.id());
    }

    @Override
    public Mono<MallCenter> findById(Actor actor, String id) {
        return accessibleMallCenter(actor, id);
    }

    @Override
    public Mono<MallCenter> create(Actor actor, MallCenterCommand command) {
        return ensureMayAssignTo(actor, command.userId())
                .then(Mono.defer(() -> ensureOwnerExists(command.userId())))
                .then(Mono.fromSupplier(() -> MallCenter.create(
                        command.name(), command.address(), command.capacityLocals(), command.userId())))
                .flatMap(mallCenterRepository::insert);
    }

    @Override
    public Mono<MallCenter> update(Actor actor, String id, MallCenterCommand command) {
        return accessibleMallCenter(actor, id)
                .flatMap(existing -> ensureMayAssignTo(actor, command.userId())
                        .then(Mono.defer(() -> ensureOwnerExists(command.userId())))
                        .thenReturn(existing.update(
                                command.name(), command.address(), command.capacityLocals(), command.userId())))
                .flatMap(mallCenterRepository::update);
    }

    @Override
    public Mono<Void> delete(Actor actor, String id) {
        return accessibleMallCenter(actor, id).flatMap(mallCenter -> mallCenterRepository.deleteById(id));
    }

    /** 404 if it does not exist, 403 if it belongs to somebody else and the actor is not an admin. */
    private Mono<MallCenter> accessibleMallCenter(Actor actor, String id) {
        return mallCenterRepository.findById(id)
                .switchIfEmpty(Mono.error(MallCenterNotFoundException::new))
                .flatMap(mallCenter -> actor.isAdmin() || mallCenter.isOwnedBy(actor.id())
                        ? Mono.just(mallCenter)
                        : Mono.error(new ForbiddenOperationException()));
    }

    private static Mono<Void> ensureMayAssignTo(Actor actor, String ownerId) {
        return actor.isAdmin() || actor.is(ownerId) ? Mono.empty() : Mono.error(new ForbiddenOperationException());
    }

    private Mono<Void> ensureOwnerExists(String userId) {
        return userRepository.findById(userId)
                .switchIfEmpty(Mono.error(UserNotFoundException::new))
                .then();
    }
}
