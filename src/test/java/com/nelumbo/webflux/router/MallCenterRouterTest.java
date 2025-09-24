package com.nelumbo.webflux.router;

import com.nelumbo.webflux.config.CustomAuthenticationEntryPoint;
import com.nelumbo.webflux.config.JwtAuthenticationFilter;
import com.nelumbo.webflux.config.SecurityConfig;
import com.nelumbo.webflux.config.security.JwtService;
import com.nelumbo.webflux.dto.response.MallCenterResponse;
import com.nelumbo.webflux.entity.User;
import com.nelumbo.webflux.handler.MallCenterHandler;
import com.nelumbo.webflux.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@WebFluxTest
@Import({MallCenterRouter.class, SecurityConfig.class, JwtAuthenticationFilter.class, CustomAuthenticationEntryPoint.class})
class MallCenterRouterTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private MallCenterHandler mallCenterHandler;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    private String token;

    @BeforeEach
    void setUp() {
        token = "test-token";
        User user = new User();
        user.setId("1");
        user.setEmail("test@test.com");
        user.setRole("ROLE_ADMIN");

        given(jwtService.extractUid(token)).willReturn("1");
        given(jwtService.extractRole(token)).willReturn("ROLE_ADMIN");
        given(userRepository.findById("1")).willReturn(Mono.just(user));
    }

    @Test
    void testGetAllMallCenters() {
        MallCenterResponse mallCenterResponse = new MallCenterResponse();
        mallCenterResponse.setId("1");
        mallCenterResponse.setName("Mall A");

        given(mallCenterHandler.getAllMallCenters()).willReturn(ServerResponse.ok().body(Flux.just(mallCenterResponse), MallCenterResponse.class));

        webTestClient.get().uri("/mall-center/")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(MallCenterResponse.class).hasSize(1);
    }

    @Test
    void testGetIdMallCenters() {
        MallCenterResponse mallCenterResponse = new MallCenterResponse();
        mallCenterResponse.setId("1");
        mallCenterResponse.setName("Mall A");

        given(mallCenterHandler.getIdMallCenters(any())).willReturn(ServerResponse.ok().body(Mono.just(mallCenterResponse), MallCenterResponse.class));

        webTestClient.get().uri("/mall-center/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody(MallCenterResponse.class);
    }

    @Test
    void testCreateMallCenter() {
        given(mallCenterHandler.createMallCenter(any())).willReturn(ServerResponse.status(201).build());

        webTestClient.post().uri("/mall-center/")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{ \"name\": \"New Mall\" }")
                .exchange()
                .expectStatus().isCreated();
    }

    @Test
    void testUpdateMallCenter() {
        given(mallCenterHandler.updateMallCenter(any())).willReturn(ServerResponse.ok().build());

        webTestClient.put().uri("/mall-center/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{ \"name\": \"Updated Mall\" }")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void testDeleteMallCenter() {
        given(mallCenterHandler.deleteMallCenter(any())).willReturn(ServerResponse.noContent().build());

        webTestClient.delete().uri("/mall-center/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isNoContent();
    }
}
