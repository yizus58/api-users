package com.nelumbo.webflux.infrastructure.adapter.in.web;

import com.nelumbo.webflux.application.port.in.UserDetails;
import com.nelumbo.webflux.domain.model.User;
import com.nelumbo.webflux.infrastructure.adapter.out.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecurityRulesTest extends WebLayerTestSupport {

    private static final String CREATE = "{\"username\":\"new\",\"email\":\"new@mail.com\",\"password\":\"secret123\"}";
    private static final String UPDATE = "{\"username\":\"socio\",\"email\":\"socio@mail.com\",\"password\":\"secret123\"}";
    private static final String FORBIDDEN = "{\"error\":\"No tiene permisos para realizar esta operación.\"}";

    @Test
    void socio_cannotCreateUsers() {
        client.post().uri("/user/").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE).exchange()
                .expectStatus().isForbidden()
                .expectBody().json(FORBIDDEN, true);
        verify(manageUsers, never()).create(any());
    }

    @Test
    void socio_cannotDeleteUsers() {
        client.delete().uri("/user/admin-id").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isForbidden();
        verify(manageUsers, never()).delete(any(), anyString());
    }

    @Test
    void admin_canCreateAndDelete() {
        when(manageUsers.create(any())).thenReturn(Mono.just(User.newPartner("new", "new@mail.com", "h")));
        when(manageUsers.delete(ADMIN_ACTOR, "socio-id")).thenReturn(Mono.empty());

        client.post().uri("/user/").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE).exchange()
                .expectStatus().isOk();
        client.delete().uri("/user/socio-id").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void anonymous_createOrDelete_is401() {
        client.post().uri("/user/").contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE).exchange()
                .expectStatus().isUnauthorized();
        client.delete().uri("/user/socio-id").exchange().expectStatus().isUnauthorized();
        client.put().uri("/user/socio-id").contentType(MediaType.APPLICATION_JSON).bodyValue(UPDATE).exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void socio_canUpdateItself_butNotOthers() {
        when(manageUsers.update(eq("socio-id"), any())).thenReturn(Mono.just(SOCIO));

        client.put().uri("/user/socio-id").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(UPDATE).exchange()
                .expectStatus().isOk();
        client.put().uri("/user/admin-id").headers(h -> h.setBearerAuth(socioToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(UPDATE).exchange()
                .expectStatus().isForbidden();
        verify(manageUsers, never()).update(eq("admin-id"), any());
    }

    @Test
    void admin_canUpdateAnyUser() {
        when(manageUsers.update(eq("socio-id"), any())).thenReturn(Mono.just(SOCIO));

        client.put().uri("/user/socio-id").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(UPDATE).exchange()
                .expectStatus().isOk();
    }

    @Test
    void roleComesFromTheDatabase_notFromTheToken() {
        // Token says ADMIN, but the stored user is a SOCIO (e.g. demoted after login).
        User demoted = new User("demoted-id", "demoted", "d@mail.com", "h", "SOCIO");
        when(userRepositoryPort.findById("demoted-id")).thenReturn(Mono.just(demoted));
        String token = jwtService.generateToken("demoted", Map.of("uid", "demoted-id", "role", "ADMIN"));

        client.post().uri("/user/").headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE).exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void garbageToken_is401NotA500() {
        client.get().uri("/user/").headers(h -> h.setBearerAuth("garbage.token.value")).exchange()
                .expectStatus().isUnauthorized()
                .expectBody(String.class).isEqualTo("Token JWT inválido o firma no válida");
    }

    @Test
    void tokenSignedWithAnotherKey_is401() {
        JwtService other = new JwtService("another-test-only-key-that-is-long-enough-0123456789", 6);
        String forged = other.generateToken("admin", Map.of("uid", "admin-id", "role", "ADMIN"));

        client.get().uri("/user/").headers(h -> h.setBearerAuth(forged)).exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void expiredToken_is401() {
        JwtService expiring = new JwtService(SIGNING_KEY, -1);
        String expired = expiring.generateToken("admin", Map.of("uid", "admin-id", "role", "ADMIN"));

        client.get().uri("/user/").headers(h -> h.setBearerAuth(expired)).exchange()
                .expectStatus().isUnauthorized()
                .expectBody(String.class).isEqualTo("El token JWT ha expirado");
    }

    @Test
    void tokenOfDeletedUser_is403() {
        when(userRepositoryPort.findById("gone")).thenReturn(Mono.empty());
        String token = jwtService.generateToken("gone", Map.of("uid", "gone", "role", "ADMIN"));

        client.get().uri("/user/").headers(h -> h.setBearerAuth(token)).exchange()
                .expectStatus().isForbidden()
                .expectBody(String.class).isEqualTo("Usuario no encontrado");
    }

    @Test
    void tokenWithoutUid_is401() {
        String token = jwtService.generateToken("admin", Map.of("role", "ADMIN"));

        client.get().uri("/user/").headers(h -> h.setBearerAuth(token)).exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void jwtFilterRunsOncePerRequest() {
        when(manageUsers.findAll()).thenReturn(Flux.empty());

        client.get().uri("/user/").headers(h -> h.setBearerAuth(adminToken())).exchange().expectStatus().isOk();
        verify(userRepositoryPort, times(1)).findById("admin-id");
    }

    @Test
    void socio_canUseMallCenters() {
        when(manageMallCenters.findAll(SOCIO_ACTOR)).thenReturn(Flux.empty());

        client.get().uri("/mall-center/").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isOk().expectBody().json("[]");
    }

    @Test
    void socio_cannotListUsersOrOpenTheHtmlView() {
        client.get().uri("/user/").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isForbidden().expectBody().json(FORBIDDEN, true);
        client.get().uri("/user").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isForbidden();
        client.get().uri("/user/reactive").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isForbidden();
        verify(manageUsers, never()).findAll();
    }

    @Test
    void socio_canReadItself_butNotOthers() {
        when(manageUsers.findById("socio-id")).thenReturn(Mono.just(new UserDetails(SOCIO, List.of())));

        client.get().uri("/user/socio-id").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.id").isEqualTo("socio-id");
        client.get().uri("/user/admin-id").headers(h -> h.setBearerAuth(socioToken())).exchange()
                .expectStatus().isForbidden().expectBody().json(FORBIDDEN, true);
        verify(manageUsers, never()).findById("admin-id");
    }

    @Test
    void admin_canReadAnyUser() {
        when(manageUsers.findById("socio-id")).thenReturn(Mono.just(new UserDetails(SOCIO, List.of())));

        client.get().uri("/user/socio-id").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isOk();
    }
}
