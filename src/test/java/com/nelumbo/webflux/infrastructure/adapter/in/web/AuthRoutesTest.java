package com.nelumbo.webflux.infrastructure.adapter.in.web;

import com.nelumbo.webflux.application.port.in.LoginCommand;
import com.nelumbo.webflux.application.port.in.LoginResult;
import com.nelumbo.webflux.domain.exception.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthRoutesTest extends WebLayerTestSupport {

    private static final String VALID = "{\"email\":\"admin@mail.com\",\"password\":\"secret123\"}";

    @Test
    void login_ok_returnsUserAndBearerToken() {
        when(loginUseCase.login(new LoginCommand("admin@mail.com", "secret123")))
                .thenReturn(Mono.just(new LoginResult(ADMIN, "jwt-token")));

        client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON).bodyValue(VALID)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .json("{\"id\":\"admin-id\",\"username\":\"admin\",\"email\":\"admin@mail.com\",\"role\":\"ADMIN\","
                        + "\"tokenType\":\"Bearer\",\"accessToken\":\"jwt-token\"}", true);
    }

    @Test
    void login_badCredentials_is401WithGenericMessage() {
        when(loginUseCase.login(any())).thenReturn(Mono.error(new InvalidCredentialsException()));

        client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON).bodyValue(VALID)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_PLAIN)
                .expectBody(String.class).isEqualTo("Credenciales incorrectas");
    }

    @Test
    void login_invalidEmail_is400AndUseCaseNotCalled() {
        client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"not-an-email\",\"password\":\"secret123\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).value(body -> org.assertj.core.api.Assertions.assertThat(body).startsWith("email: "));
        verify(loginUseCase, never()).login(any());
    }

    @Test
    void login_shortPassword_is400() {
        client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"a@mail.com\",\"password\":\"123\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("password: La password debe tener entre 6 y 255 caracteres");
    }

    @Test
    void login_emptyBody_is400() {
        client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("Request body cannot be empty.");
    }

    @Test
    void login_malformedJson_is400() {
        client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON).bodyValue("{\"email\":")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("Failed to read HTTP message");
    }

    @Test
    void login_isPublic_noTokenNeeded_andUnexpectedErrorsAreGeneric500() {
        when(loginUseCase.login(any())).thenReturn(Mono.error(new IllegalStateException("db password is xyz")));

        client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON).bodyValue(VALID)
                .exchange()
                .expectStatus().isEqualTo(500)
                .expectBody().json("{\"message\":\"An unexpected error occurred\"}", true);
    }
}
