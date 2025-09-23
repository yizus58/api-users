package com.nelumbo.webflux.router;

import com.nelumbo.webflux.config.CustomAuthenticationEntryPoint;
import com.nelumbo.webflux.config.initialization.DatabaseInitializer;
import com.nelumbo.webflux.dto.request.LoginRequest;
import com.nelumbo.webflux.dto.response.UserLoginResponse;
import com.nelumbo.webflux.handler.AuthHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureWebTestClient
class AuthRouterTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private AuthHandler authHandler;

    @MockBean
    private CustomAuthenticationEntryPoint customAuthenticationEntryPoint;

    @MockBean
    private DatabaseInitializer databaseInitializer;

    @BeforeEach
    void setUp() {
        when(customAuthenticationEntryPoint.commence(any(), any())).thenReturn(Mono.empty());
    }

    @Test
    void testLoginRoute() {
        LoginRequest loginRequest = new LoginRequest("admin@mail.com", "admin123");
        UserLoginResponse loginResponse = new UserLoginResponse();

        when(authHandler.login(any())).thenReturn(ServerResponse.ok().bodyValue(loginResponse));

        webTestClient
                .mutateWith(SecurityMockServerConfigurers.csrf())
                .post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Mono.just(loginRequest), LoginRequest.class)
                .exchange()
                .expectStatus().isOk()
                .expectBody(UserLoginResponse.class)
                .isEqualTo(loginResponse);
    }
}
