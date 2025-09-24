package com.nelumbo.webflux.router;

import com.nelumbo.webflux.config.security.JwtService;
import com.nelumbo.webflux.dto.response.MallCenterResponse;
import com.nelumbo.webflux.handler.MallCenterHandler;
import com.nelumbo.webflux.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@WebFluxTest
@Import(MallCenterRouter.class)
class MallCenterRouterTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private MallCenterHandler mallCenterHandler;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    @Test
    void testGetAllMallCenters() {
        MallCenterResponse mallCenterResponse = new MallCenterResponse();
        mallCenterResponse.setId("1");
        mallCenterResponse.setName("Mall A");

        given(mallCenterHandler.getAllMallCenters()).willReturn(ServerResponse.ok().body(Flux.just(mallCenterResponse), MallCenterResponse.class));

        webTestClient.get().uri("/mall-center/")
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
                .exchange()
                .expectStatus().isOk()
                .expectBody(MallCenterResponse.class);
    }

    @Test
    void testCreateMallCenter() {
        given(mallCenterHandler.createMallCenter(any())).willReturn(ServerResponse.status(201).build());

        webTestClient.post().uri("/mall-center/")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{ \"name\": \"New Mall\" }")
                .exchange()
                .expectStatus().isCreated();
    }

    @Test
    void testUpdateMallCenter() {
        given(mallCenterHandler.updateMallCenter(any())).willReturn(ServerResponse.ok().build());

        webTestClient.put().uri("/mall-center/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{ \"name\": \"Updated Mall\" }")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void testDeleteMallCenter() {
        given(mallCenterHandler.deleteMallCenter(any())).willReturn(ServerResponse.noContent().build());

        webTestClient.delete().uri("/mall-center/1")
                .exchange()
                .expectStatus().isNoContent();
    }
}
