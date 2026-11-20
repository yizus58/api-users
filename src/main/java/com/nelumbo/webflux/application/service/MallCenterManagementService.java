package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.MallCenterCommand;
import com.nelumbo.webflux.application.port.in.ManageMallCentersUseCase;
import com.nelumbo.webflux.application.port.out.MallCenterRepositoryPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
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
    public Flux<MallCenter> findAll() {
        return mallCenterRepository.findAll();
    }

    @Override
    public Mono<MallCenter> findById(String id) {
        return existingMallCenter(id);
    }

    @Override
    public Mono<MallCenter> create(MallCenterCommand command) {
        return ensureOwnerExists(command.userId())
                .then(Mono.fromSupplier(() -> MallCenter.create(
                        command.name(), command.address(), command.capacityLocals(), command.userId())))
                .flatMap(mallCenterRepository::insert);
    }

    @Override
    public Mono<MallCenter> update(String id, MallCenterCommand command) {
        return existingMallCenter(id)
                .flatMap(existing -> ensureOwnerExists(command.userId())
                        .thenReturn(existing.update(
                                command.name(), command.address(), command.capacityLocals(), command.userId())))
                .flatMap(mallCenterRepository::update);
    }

    @Override
    public Mono<Void> delete(String id) {
        return existingMallCenter(id).flatMap(mallCenter -> mallCenterRepository.deleteById(id));
    }

    private Mono<MallCenter> existingMallCenter(String id) {
        return mallCenterRepository.findById(id).switchIfEmpty(Mono.error(MallCenterNotFoundException::new));
    }

    private Mono<Void> ensureOwnerExists(String userId) {
        return userRepository.findById(userId)
                .switchIfEmpty(Mono.error(UserNotFoundException::new))
                .then();
    }
}
