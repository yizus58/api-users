package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.CreateUserCommand;
import com.nelumbo.webflux.application.port.in.ManageUsersUseCase;
import com.nelumbo.webflux.application.port.in.UpdateUserCommand;
import com.nelumbo.webflux.application.port.in.UserDetails;
import com.nelumbo.webflux.application.port.out.MallCenterRepositoryPort;
import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.exception.DuplicateEmailException;
import com.nelumbo.webflux.domain.exception.DuplicateUsernameException;
import com.nelumbo.webflux.domain.exception.UserNotFoundException;
import com.nelumbo.webflux.domain.model.User;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class UserManagementService implements ManageUsersUseCase {

    private final UserRepositoryPort userRepository;
    private final MallCenterRepositoryPort mallCenterRepository;
    private final PasswordHasherPort passwordHasher;

    public UserManagementService(UserRepositoryPort userRepository,
                                 MallCenterRepositoryPort mallCenterRepository,
                                 PasswordHasherPort passwordHasher) {
        this.userRepository = userRepository;
        this.mallCenterRepository = mallCenterRepository;
        this.passwordHasher = passwordHasher;
    }

    @Override
    public Flux<User> findAll() {
        return userRepository.findAll();
    }

    @Override
    public Mono<UserDetails> findById(String id) {
        return existingUser(id)
                .flatMap(user -> mallCenterRepository.findByUserId(id)
                        .collectList()
                        .map(mallCenters -> new UserDetails(user, mallCenters)));
    }

    @Override
    public Mono<User> create(CreateUserCommand command) {
        return ensureEmailFree(command.email(), null)
                .then(Mono.defer(() -> ensureUsernameFree(command.username(), null)))
                .then(Mono.defer(() -> passwordHasher.hash(command.password())))
                .map(hash -> User.newPartner(command.username(), command.email(), hash))
                .flatMap(userRepository::insert);
    }

    @Override
    public Mono<User> update(String id, UpdateUserCommand command) {
        return existingUser(id)
                .flatMap(existing -> ensureEmailFree(command.email(), id)
                        .then(Mono.defer(() -> ensureUsernameFree(command.username(), id)))
                        .thenReturn(existing.withProfile(command.username(), command.email())))
                .flatMap(user -> hasText(command.password())
                        ? passwordHasher.hash(command.password()).map(user::withPasswordHash)
                        : Mono.just(user))
                .flatMap(userRepository::update);
    }

    @Override
    public Mono<Void> delete(String id) {
        return existingUser(id).flatMap(user -> userRepository.deleteById(id));
    }

    private Mono<User> existingUser(String id) {
        return userRepository.findById(id).switchIfEmpty(Mono.error(UserNotFoundException::new));
    }

    /** Fails if another user (not {@code ownId}) already uses the email. */
    private Mono<Void> ensureEmailFree(String email, String ownId) {
        return userRepository.findByEmail(email)
                .filter(found -> !found.hasId(ownId))
                .flatMap(found -> Mono.<Void>error(new DuplicateEmailException(email)))
                .then();
    }

    private Mono<Void> ensureUsernameFree(String username, String ownId) {
        return userRepository.findByUsername(username)
                .filter(found -> !found.hasId(ownId))
                .flatMap(found -> Mono.<Void>error(new DuplicateUsernameException(username)))
                .then();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isEmpty();
    }
}
