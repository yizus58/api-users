package com.nelumbo.webflux.infrastructure.adapter.in.web;

import com.nelumbo.webflux.application.port.in.MallCenterCommand;
import com.nelumbo.webflux.domain.exception.MallCenterNotFoundException;
import com.nelumbo.webflux.domain.exception.UserNotFoundException;
import com.nelumbo.webflux.domain.model.MallCenter;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MallCenterRoutesTest extends WebLayerTestSupport {

    private static final MallCenter MALL = new MallCenter("m1", "Mall", "Calle 1", 100L, "u1");
    private static final String MALL_JSON =
            "{\"id\":\"m1\",\"name\":\"Mall\",\"address\":\"Calle 1\",\"capacityLocals\":100,\"userId\":\"u1\"}";
    private static final String BODY = "{\"name\":\"Mall\",\"address\":\"Calle 1\",\"capacityLocals\":\"100L\",\"userId\":\"u1\"}";

    @Test
    void list_and_getById() {
        when(manageMallCenters.findAll()).thenReturn(Flux.just(MALL));
        when(manageMallCenters.findById("m1")).thenReturn(Mono.just(MALL));

        client.get().uri("/mall-center/").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isOk().expectBody().json("[" + MALL_JSON + "]", true);
        client.get().uri("/mall-center/m1").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isOk().expectBody().json(MALL_JSON, true);
    }

    @Test
    void getById_unknown_is404() {
        when(manageMallCenters.findById("x")).thenReturn(Mono.error(new MallCenterNotFoundException()));

        client.get().uri("/mall-center/x").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isNotFound()
                .expectBody(String.class).isEqualTo("No se encontro el centro comercial");
    }

    @Test
    void create_acceptsLongLiteralCapacity_is201() {
        when(manageMallCenters.create(new MallCenterCommand("Mall", "Calle 1", 100L, "u1"))).thenReturn(Mono.just(MALL));

        client.post().uri("/mall-center/").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY).exchange()
                .expectStatus().isCreated()
                .expectBody().json(MALL_JSON, true);
    }

    @Test
    void create_nonNumericCapacity_is400() {
        client.post().uri("/mall-center/").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Mall\",\"address\":\"Calle 1\",\"capacityLocals\":\"abc\",\"userId\":\"u1\"}").exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("capacityLocals: La capacityLocals debe ser un número entero");
        verify(manageMallCenters, never()).create(any());
    }

    @Test
    void create_missingFields_is400() {
        client.post().uri("/mall-center/").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"\",\"address\":\"Calle 1\",\"capacityLocals\":\"5\",\"userId\":\"u1\"}").exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("name: El name es obligatorio");
    }

    @Test
    void create_emptyBody_is400() {
        client.post().uri("/mall-center/").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("Request body cannot be empty for created.");
    }

    @Test
    void create_unknownOwner_is404() {
        when(manageMallCenters.create(any())).thenReturn(Mono.error(new UserNotFoundException()));

        client.post().uri("/mall-center/").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY).exchange()
                .expectStatus().isNotFound()
                .expectBody(String.class).isEqualTo("No se encontro el usuario");
    }

    @Test
    void update_ok_unknown_and_emptyBody() {
        when(manageMallCenters.update(eq("m1"), any())).thenReturn(Mono.just(MALL));
        when(manageMallCenters.update(eq("x"), any())).thenReturn(Mono.error(new MallCenterNotFoundException()));

        client.put().uri("/mall-center/m1").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY).exchange()
                .expectStatus().isOk().expectBody().json(MALL_JSON, true);
        client.put().uri("/mall-center/x").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(BODY).exchange()
                .expectStatus().isNotFound();
        client.put().uri("/mall-center/m1").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("Request body cannot be empty for update.");
    }

    @Test
    void delete_ok_and_unknown() {
        when(manageMallCenters.delete("m1")).thenReturn(Mono.empty());
        when(manageMallCenters.delete("x")).thenReturn(Mono.error(new MallCenterNotFoundException()));

        client.delete().uri("/mall-center/m1").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isNoContent();
        client.delete().uri("/mall-center/x").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isNotFound();
    }
}
