package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.LoginCommand;
import com.nelumbo.webflux.application.port.in.LoginResult;
import com.nelumbo.webflux.application.port.in.LoginUseCase;
import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import com.nelumbo.webflux.application.port.out.TokenProviderPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.exception.InvalidCredentialsException;
import com.nelumbo.webflux.domain.exception.UserNotFoundException;
import reactor.core.publisher.Mono;

public class AuthenticationService implements LoginUseCase {

    private final UserRepositoryPort userRepository;
    private final PasswordHasherPort passwordHasher;
    private final TokenProviderPort tokenProvider;

    public AuthenticationService(UserRepositoryPort userRepository,
                                 PasswordHasherPort passwordHasher,
                                 TokenProviderPort tokenProvider) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenProvider = tokenProvider;
    }

    @Override
    public Mono<LoginResult> login(LoginCommand command) {
        return userRepository.findByEmail(command.email())
                .switchIfEmpty(Mono.error(UserNotFoundException::new))
                .flatMap(user -> passwordHasher.verify(command.password(), user.getPasswordHash())
                        .flatMap(matches -> Boolean.TRUE.equals(matches)
                                ? Mono.fromCallable(() -> new LoginResult(user, tokenProvider.issueAccessToken(user)))
                                : Mono.error(new InvalidCredentialsException())));
    }
}
