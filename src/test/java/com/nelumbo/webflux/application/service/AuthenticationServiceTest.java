package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.LoginCommand;
import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import com.nelumbo.webflux.application.port.out.TokenProviderPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.exception.InvalidCredentialsException;
import com.nelumbo.webflux.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserRepositoryPort userRepository;
    @Mock
    private PasswordHasherPort passwordHasher;
    @Mock
    private TokenProviderPort tokenProvider;

    private AuthenticationService service;
    private final User user = new User("u1", "ana", "ana@mail.com", "stored-hash", "SOCIO");

    @BeforeEach
    void setUp() {
        service = new AuthenticationService(userRepository, passwordHasher, tokenProvider);
    }

    @Test
    void login_withValidCredentials_returnsUserAndToken() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Mono.just(user));
        when(passwordHasher.verify("secret123", "stored-hash")).thenReturn(Mono.just(true));
        when(tokenProvider.issueAccessToken(user)).thenReturn("token");

        StepVerifier.create(service.login(new LoginCommand("ana@mail.com", "secret123")))
                .expectNextMatches(result -> result.user().equals(user) && result.accessToken().equals("token"))
                .verifyComplete();
    }

    @Test
    void login_withWrongPassword_failsWithInvalidCredentials() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Mono.just(user));
        when(passwordHasher.verify("wrong", "stored-hash")).thenReturn(Mono.just(false));

        StepVerifier.create(service.login(new LoginCommand("ana@mail.com", "wrong")))
                .expectError(InvalidCredentialsException.class)
                .verify();
        verify(tokenProvider, never()).issueAccessToken(any());
    }

    @Test
    void login_withUnknownEmail_failsExactlyLikeAWrongPassword_afterADummyPasswordCheck() {
        when(userRepository.findByEmail("nobody@mail.com")).thenReturn(Mono.empty());
        when(passwordHasher.verify("whatever", null)).thenReturn(Mono.just(false));

        StepVerifier.create(service.login(new LoginCommand("nobody@mail.com", "whatever")))
                .expectErrorSatisfies(e -> org.assertj.core.api.Assertions.assertThat(e)
                        .isInstanceOf(InvalidCredentialsException.class)
                        .hasMessage("Credenciales incorrectas"))
                .verify();
        verify(passwordHasher).verify("whatever", null);
        verify(tokenProvider, never()).issueAccessToken(any());
    }

    @Test
    void login_whenHasherWronglyReturnsTrueForUnknownUser_stillFails() {
        when(userRepository.findByEmail("nobody@mail.com")).thenReturn(Mono.empty());
        when(passwordHasher.verify("whatever", null)).thenReturn(Mono.just(true));

        StepVerifier.create(service.login(new LoginCommand("nobody@mail.com", "whatever")))
                .expectError(InvalidCredentialsException.class)
                .verify();
    }
}
