package com.nelumbo.webflux.integration;

import com.nelumbo.webflux.support.RequiresPostgres;
import com.nelumbo.webflux.support.TestPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The whole application over HTTP against a real PostgreSQL: schema.sql, admin seed, R2DBC adapters,
 * BCrypt, JWT, security rules and the global error handler.
 */
@RequiresPostgres
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "admin.password=" + ApiIntegrationTest.ADMIN_PASSWORD,
        "app.security.jwt.secret=test-only-signing-key-not-used-outside-tests-0123456789",
        "app.database.create-if-missing=false"})
class ApiIntegrationTest {

    static final String ADMIN_PASSWORD = "test-only-admin-password";

    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry registry) {
        TestPostgres.registerProperties(registry);
    }

    @Autowired
    private WebTestClient client;
    @Autowired
    private DatabaseClient db;

    @BeforeEach
    void onlyTheSeededAdminRemains() {
        db.sql("DELETE FROM mall_centers").then()
                .then(db.sql("DELETE FROM users WHERE email <> 'admin@mail.com'").then())
                .block();
    }

    @Test
    void adminIsSeeded_andCanLogIn() {
        client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("email", "admin@mail.com", "password", ADMIN_PASSWORD)).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.role").isEqualTo("ADMIN")
                .jsonPath("$.tokenType").isEqualTo("Bearer")
                .jsonPath("$.accessToken").isNotEmpty();
    }

    @Test
    void login_unknownEmailAndWrongPassword_areIndistinguishable() {
        var wrongPassword = client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("email", "admin@mail.com", "password", "wrong-pass-123")).exchange()
                .expectStatus().isUnauthorized().expectBody(String.class).returnResult();
        var unknownEmail = client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("email", "nobody@mail.com", "password", "wrong-pass-123")).exchange()
                .expectStatus().isUnauthorized().expectBody(String.class).returnResult();

        assertThat(unknownEmail.getResponseBody()).isEqualTo(wrongPassword.getResponseBody()).isEqualTo("Credenciales incorrectas");
        assertThat(unknownEmail.getResponseHeaders().getContentType())
                .isEqualTo(wrongPassword.getResponseHeaders().getContentType());
    }

    @Test
    void fullUserAndMallCenterLifecycle_withRoleChecks() {
        String admin = login("admin@mail.com", ADMIN_PASSWORD);

        client.post().uri("/user/").headers(h -> h.setBearerAuth(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", "socio1", "email", "socio1@mail.com", "password", "secret123")).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.role").isEqualTo("SOCIO").jsonPath("$.mall_centers").isEmpty();
        String socioId = idOf("socio1", admin);

        client.post().uri("/user/").headers(h -> h.setBearerAuth(admin)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", "socio2", "email", "socio1@mail.com", "password", "secret123")).exchange()
                .expectStatus().isEqualTo(409).expectBody(String.class).isEqualTo("El email socio1@mail.com ya está registrado");

        String socio = login("socio1@mail.com", "secret123");
        client.post().uri("/user/").headers(h -> h.setBearerAuth(socio)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", "socio9", "email", "socio9@mail.com", "password", "secret123")).exchange()
                .expectStatus().isForbidden();
        String adminId = idOf("admin", admin);
        client.delete().uri("/user/" + adminId).headers(h -> h.setBearerAuth(socio)).exchange()
                .expectStatus().isForbidden();
        client.put().uri("/user/" + adminId).headers(h -> h.setBearerAuth(socio)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", "admin", "email", "admin@mail.com", "password", "hijacked1")).exchange()
                .expectStatus().isForbidden();
        client.put().uri("/user/" + socioId).headers(h -> h.setBearerAuth(socio)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", "socio1b", "email", "socio1@mail.com", "password", "secret456")).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.username").isEqualTo("socio1b");
        login("socio1@mail.com", "secret456");

        client.post().uri("/mall-center/").headers(h -> h.setBearerAuth(socio)).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Mall A", "address", "Calle 1", "capacityLocals", "100L", "userId", socioId)).exchange()
                .expectStatus().isCreated().expectBody().jsonPath("$.capacityLocals").isEqualTo(100);
        client.get().uri("/user/" + socioId).headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.mall_centers[0].name").isEqualTo("Mall A");

        // The FK from mall_centers keeps a user with mall centers from being deleted (unchanged behaviour: 500).
        client.delete().uri("/user/" + socioId).headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isEqualTo(500).expectBody().json("{\"message\":\"An unexpected error occurred\"}", true);

        db.sql("DELETE FROM mall_centers").then().block();
        client.delete().uri("/user/" + socioId).headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isNoContent();
        client.get().uri("/user/").headers(h -> h.setBearerAuth(socio)).exchange()
                .expectStatus().isForbidden().expectBody(String.class).isEqualTo("Usuario no encontrado");
    }

    @Test
    void invalidToken_is401() {
        client.get().uri("/user/").headers(h -> h.setBearerAuth("garbage.token.value")).exchange()
                .expectStatus().isUnauthorized();
    }

    private String login(String email, String password) {
        return client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("email", email, "password", password)).exchange()
                .expectStatus().isOk()
                .expectBody(Map.class).returnResult().getResponseBody().get("accessToken").toString();
    }

    @SuppressWarnings("unchecked")
    private String idOf(String username, String token) {
        return client.get().uri("/user/").headers(h -> h.setBearerAuth(token)).exchange()
                .expectStatus().isOk()
                .expectBodyList(Map.class).returnResult().getResponseBody().stream()
                .filter(u -> username.equals(u.get("username"))).findFirst().orElseThrow().get("id").toString();
    }
}
