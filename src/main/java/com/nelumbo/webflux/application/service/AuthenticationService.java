package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.LoginCommand;
import com.nelumbo.webflux.application.port.in.LoginResult;
import com.nelumbo.webflux.application.port.in.LoginUseCase;
import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import com.nelumbo.webflux.application.port.out.TokenProviderPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.exception.InvalidCredentialsException;
import com.nelumbo.webflux.domain.model.User;
import reactor.core.publisher.Mono;

import java.util.Optional;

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

    /**
     * Unknown email and wrong password fail the same way (same exception, so same status and body), and
     * both run one password check, so the response time does not reveal whether the email is registered.
     */
    @Override
    public Mono<LoginResult> login(LoginCommand command) {
        return userRepository.findByEmail(command.email())
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(user -> passwordHasher.verify(command.password(), user.map(User::getPasswordHash).orElse(null))
                        .flatMap(matches -> user.isPresent() && Boolean.TRUE.equals(matches)
                                ? Mono.fromCallable(() -> new LoginResult(user.get(), tokenProvider.issueAccessToken(user.get())))
                                : Mono.error(new InvalidCredentialsException())));
    }
}
