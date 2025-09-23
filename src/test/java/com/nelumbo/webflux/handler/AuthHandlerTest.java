package com.nelumbo.webflux.handler;

import com.nelumbo.webflux.dto.request.LoginRequest;
import com.nelumbo.webflux.dto.response.UserLoginResponse;
import com.nelumbo.webflux.exception.exceptions.InvalidCredentialsException;
import com.nelumbo.webflux.exception.exceptions.UserNotFoundException;
import com.nelumbo.webflux.service.UserService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthHandlerTest {

    @Mock
    private UserService userService;

    @Mock
    private Validator validator;

    @InjectMocks
    private AuthHandler authHandler;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        RouterFunction<ServerResponse> routerFunction = RouterFunctions.route()
                .POST("/auth/login", authHandler::login)
                .build();
        webTestClient = WebTestClient.bindToRouterFunction(routerFunction).build();
    }

    @Test
    void loginSuccessfully() {
        LoginRequest loginRequest = new LoginRequest("testuser", "password");
        UserLoginResponse loginResponse = new UserLoginResponse("1", "testuser", "testuser@test.com", "USER", "Bearer", "test-token");

        when(validator.validate(any(LoginRequest.class))).thenReturn(Collections.emptySet());
        when(userService.login(any(LoginRequest.class))).thenReturn(Mono.just(loginResponse));

        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(loginRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody(UserLoginResponse.class)
                .isEqualTo(loginResponse);
    }

    @Test
    void loginWithInvalidData() {
        LoginRequest loginRequest = new LoginRequest("", "");
        ConstraintViolation<LoginRequest> violation = mock(ConstraintViolation.class);
        when(validator.validate(any(LoginRequest.class))).thenReturn(Set.of(violation));

        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(loginRequest)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void loginUserNotFound() {
        LoginRequest loginRequest = new LoginRequest("nonexistent", "password");
        when(validator.validate(any(LoginRequest.class))).thenReturn(Collections.emptySet());
        when(userService.login(any(LoginRequest.class))).thenReturn(Mono.error(new UserNotFoundException("User not found")));

        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(loginRequest)
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void loginInvalidCredentials() {
        LoginRequest loginRequest = new LoginRequest("testuser", "wrongpassword");
        when(validator.validate(any(LoginRequest.class))).thenReturn(Collections.emptySet());
        when(userService.login(any(LoginRequest.class))).thenReturn(Mono.error(new InvalidCredentialsException("Invalid credentials")));

        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(loginRequest)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void loginWithEmptyBody() {
        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest();
    }
}
