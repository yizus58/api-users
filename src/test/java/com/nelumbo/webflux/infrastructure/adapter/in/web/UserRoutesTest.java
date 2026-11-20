package com.nelumbo.webflux.infrastructure.adapter.in.web;

import com.nelumbo.webflux.application.port.in.CreateUserCommand;
import com.nelumbo.webflux.application.port.in.UpdateUserCommand;
import com.nelumbo.webflux.application.port.in.UserDetails;
import com.nelumbo.webflux.domain.exception.DuplicateEmailException;
import com.nelumbo.webflux.domain.exception.DuplicateUsernameException;
import com.nelumbo.webflux.domain.exception.SelfDeletionException;
import com.nelumbo.webflux.domain.exception.UserHasMallCentersException;
import com.nelumbo.webflux.domain.exception.UserNotFoundException;
import com.nelumbo.webflux.domain.model.MallCenter;
import com.nelumbo.webflux.domain.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserRoutesTest extends WebLayerTestSupport {

    private static final User ANA = new User("u1", "ana", "ana@mail.com", "h", "SOCIO");
    private static final String ANA_JSON =
            "{\"id\":\"u1\",\"username\":\"ana\",\"email\":\"ana@mail.com\",\"role\":\"SOCIO\",\"mall_centers\":null}";
    private static final String CREATE = "{\"username\":\"ana\",\"email\":\"ana@mail.com\",\"password\":\"secret123\"}";

    @Test
    void anyUserEndpoint_withoutToken_is401Json() {
        client.get().uri("/user/").exchange()
                .expectStatus().isUnauthorized()
                .expectBody().json("{\"error\":\"Se requiere autenticación. Debe proporcionar un token de autorización válido.\"}");
    }

    @Test
    void list_returnsUsersWithNullMallCenters() {
        when(manageUsers.findAll()).thenReturn(Flux.just(ANA));

        client.get().uri("/user/").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isOk()
                .expectBody().json("[" + ANA_JSON + "]", true);
    }

    @Test
    void getById_includesMallCenters() {
        MallCenter mall = new MallCenter("m1", "Mall", "Calle 1", 10L, "u1");
        when(manageUsers.findById("u1")).thenReturn(Mono.just(new UserDetails(ANA, List.of(mall))));

        client.get().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isOk()
                .expectBody().json("{\"id\":\"u1\",\"username\":\"ana\",\"email\":\"ana@mail.com\",\"role\":\"SOCIO\","
                        + "\"mall_centers\":[{\"id\":\"m1\",\"name\":\"Mall\",\"address\":\"Calle 1\",\"capacityLocals\":10,\"userId\":\"u1\"}]}", true);
    }

    @Test
    void getById_unknown_is404Text() {
        when(manageUsers.findById("x")).thenReturn(Mono.error(new UserNotFoundException()));

        client.get().uri("/user/x").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isNotFound()
                .expectBody(String.class).isEqualTo("No se encontro el usuario");
    }

    @Test
    void create_ok_is200WithUser() {
        when(manageUsers.create(new CreateUserCommand("ana", "ana@mail.com", "secret123"))).thenReturn(Mono.just(ANA));

        client.post().uri("/user/").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE).exchange()
                .expectStatus().isOk()
                .expectBody().json(ANA_JSON, true);
    }

    @Test
    void create_duplicateEmail_is409() {
        when(manageUsers.create(any())).thenReturn(Mono.error(new DuplicateEmailException("ana@mail.com")));

        client.post().uri("/user/").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody(String.class).isEqualTo("El email ana@mail.com ya está registrado");
    }

    @Test
    void create_duplicateUsername_is409() {
        when(manageUsers.create(any())).thenReturn(Mono.error(new DuplicateUsernameException("ana")));

        client.post().uri("/user/").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(CREATE).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody(String.class).isEqualTo("El nombre de usuario ana ya está registrado");
    }

    @Test
    void create_invalidFields_is400WithSortedMessages() {
        client.post().uri("/user/").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"username\":\"bad name\",\"email\":\"bad\",\"password\":\"secret123\"}").exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("email: El email no es válido, "
                        + "username: El username solo puede contener letras, números, puntos, guiones y guiones bajos");
        verify(manageUsers, never()).create(any());
    }

    @Test
    void create_emptyBody_is400() {
        client.post().uri("/user/").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("Request body cannot be empty for created.");
    }

    @Test
    void create_malformedJson_is400() {
        client.post().uri("/user/").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"username\":").exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("Failed to read HTTP message");
    }

    @Test
    void update_ok() {
        User updated = new User("u1", "ana2", "ana@mail.com", "h", "SOCIO");
        when(manageUsers.update("u1", new UpdateUserCommand("ana2", "ana@mail.com", "secret123"))).thenReturn(Mono.just(updated));

        client.put().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"username\":\"ana2\",\"email\":\"ana@mail.com\",\"password\":\"secret123\"}").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.username").isEqualTo("ana2").jsonPath("$.mall_centers").isEmpty();
    }

    @Test
    void update_allFieldsMissing_is400() {
        client.put().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}").exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("At least one field must be provided for update.");
    }

    @Test
    void update_emptyBody_is400() {
        client.put().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("Request body cannot be empty for update.");
    }

    @Test
    void update_invalid_is400() {
        client.put().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"username\":\"ana\",\"email\":\"bad\",\"password\":\"secret123\"}").exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class).isEqualTo("email: El email no es válido");
        verify(manageUsers, never()).update(anyString(), any());
    }

    @Test
    void update_unknown_is404_andDuplicate_is409() {
        when(manageUsers.update(eq("x"), any())).thenReturn(Mono.error(new UserNotFoundException()));
        when(manageUsers.update(eq("u1"), any())).thenReturn(Mono.error(new DuplicateEmailException("admin@mail.com")));
        String body = "{\"username\":\"ana\",\"email\":\"admin@mail.com\",\"password\":\"secret123\"}";

        client.put().uri("/user/x").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange()
                .expectStatus().isNotFound();
        client.put().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody(String.class).isEqualTo("El email admin@mail.com ya está registrado");
    }

    @Test
    void delete_ok_is204_andUnknown_is404() {
        when(manageUsers.delete(ADMIN_ACTOR, "u1")).thenReturn(Mono.empty());
        when(manageUsers.delete(ADMIN_ACTOR, "x")).thenReturn(Mono.error(new UserNotFoundException()));

        client.delete().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isNoContent();
        client.delete().uri("/user/x").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isNotFound()
                .expectBody(String.class).isEqualTo("No se encontro el usuario");
    }

    @Test
    void delete_userOwningMallCenters_is409() {
        when(manageUsers.delete(ADMIN_ACTOR, "u1")).thenReturn(Mono.error(new UserHasMallCentersException()));

        client.delete().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody(String.class).isEqualTo(UserHasMallCentersException.MESSAGE);
    }

    @Test
    void delete_ownAccount_is409() {
        when(manageUsers.delete(ADMIN_ACTOR, "admin-id")).thenReturn(Mono.error(new SelfDeletionException()));

        client.delete().uri("/user/admin-id").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody(String.class).isEqualTo(SelfDeletionException.MESSAGE);
    }

    @Test
    void unexpectedError_isGeneric500WithoutInternals() {
        when(manageUsers.delete(ADMIN_ACTOR, "u1")).thenReturn(Mono.error(new IllegalStateException("constraint fk_x on table users")));

        client.delete().uri("/user/u1").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isEqualTo(500)
                .expectBody().json("{\"message\":\"An unexpected error occurred\"}", true);
    }

    @Test
    void unknownRoute_is404Json() {
        client.get().uri("/does-not-exist").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON);
    }

    @Test
    void reactiveView_rendersUsersAsHtml() {
        when(manageUsers.findAll()).thenReturn(Flux.just(ANA));

        client.mutate().responseTimeout(java.time.Duration.ofSeconds(15)).build()
                .get().uri("/user/reactive").headers(h -> h.setBearerAuth(adminToken())).exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_HTML)
                .expectBody(String.class).value(html -> org.assertj.core.api.Assertions.assertThat(html)
                        .contains("<td>u1</td>").contains("<td>ana@mail.com</td>").contains("<td>SOCIO</td>"));
    }
}
