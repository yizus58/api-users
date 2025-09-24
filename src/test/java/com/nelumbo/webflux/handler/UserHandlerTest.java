package com.nelumbo.webflux.handler;

import com.nelumbo.webflux.dto.request.UserCreateRequest;
import com.nelumbo.webflux.dto.request.UserUpdateRequest;
import com.nelumbo.webflux.dto.response.UserResponse;
import com.nelumbo.webflux.exception.exceptions.DuplicateEmailException;
import com.nelumbo.webflux.exception.exceptions.DuplicateUsernameException;
import com.nelumbo.webflux.exception.exceptions.InvalidCredentialsException;
import com.nelumbo.webflux.exception.exceptions.UserNotFoundException;
import com.nelumbo.webflux.service.UserService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.HandlerStrategies;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.reactive.result.view.View;
import org.springframework.web.reactive.result.view.ViewResolver;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.hamcrest.Matchers;

@ExtendWith(MockitoExtension.class)
public class UserHandlerTest {

    @Mock
    private UserService userService;

    @Mock
    private Validator validator;

    @InjectMocks
    private UserHandler userHandler;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        RouterFunction<ServerResponse> routerFunction = RouterFunctions.route()
                .GET("/users", request -> userHandler.getAllUsers())
                .GET("/users/reactive", request -> userHandler.getAllUsersReactive())
                .GET("/users/{id}", userHandler::getUserId)
                .POST("/users", userHandler::createUser)
                .PUT("/users/{id}", userHandler::updateUser)
                .DELETE("/users/{id}", userHandler::deleteUser)
                .build();

        ViewResolver mockViewResolver = (viewName, locale) -> {
            View mockView = (model, mediaType, exchange) -> exchange.getResponse().setComplete();
            return Mono.just(mockView);
        };

        HandlerStrategies strategies = HandlerStrategies.builder()
                .viewResolver(mockViewResolver)
                .build();

        webTestClient = WebTestClient.bindToRouterFunction(routerFunction)
                .handlerStrategies(strategies)
                .build();
    }

    @Test
    void getAllUsers() {
        UserResponse userResponse = new UserResponse("1", "testuser", "test@example.com", "SOCIO", null);
        when(userService.getAll()).thenReturn(Flux.just(userResponse));

        webTestClient.get().uri("/users")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(UserResponse.class).hasSize(1);
    }

    @Test
    void getAllUsersReactive() {
        when(userService.getAll()).thenReturn(Flux.empty());
        webTestClient.get().uri("/users/reactive").exchange().expectStatus().isOk();
    }

    @Test
    void getUserIdFound() {
        UserResponse userResponse = new UserResponse("1", "testuser", "test@example.com", "SOCIO", null);
        when(userService.getById("1")).thenReturn(Mono.just(userResponse));

        webTestClient.get().uri("/users/1")
                .exchange()
                .expectStatus().isOk()
                .expectBody(UserResponse.class);
    }

    @Test
    void getUserIdNotFound() {
        when(userService.getById("1")).thenReturn(Mono.error(new UserNotFoundException("User not found")));

        webTestClient.get().uri("/users/1")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void createUserSuccessfully() {
        UserCreateRequest createRequest = new UserCreateRequest("newuser", "password", "new@example.com");
        UserResponse userResponse = new UserResponse("1", "newuser", "new@example.com", "SOCIO", null);

        when(validator.validate(any(UserCreateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(Mono.just(userResponse));

        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody(UserResponse.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void createUserValidationError() {
        UserCreateRequest createRequest = new UserCreateRequest("", "", "");
        ConstraintViolation<UserCreateRequest> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("username");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must not be empty");
        when(validator.validate(any(UserCreateRequest.class))).thenReturn(Set.of(violation));

        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createRequest)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void createUserWithMalformedJsonShouldReturnBadRequest() {
        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue("{ \"username\": \"test ")) // Malformed JSON: missing closing quote and brace
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void createUserWithEmptyBodyShouldReturnBadRequest() {
        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void createUserWithDuplicateEmailException() {
        when(validator.validate(any(UserCreateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(Mono.error(new DuplicateEmailException("Email already in use")));

        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UserCreateRequest("test", "test", "test"))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    void createUserWithDuplicateUsernameException() {
        when(validator.validate(any(UserCreateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(Mono.error(new DuplicateUsernameException("Username already in use")));

        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UserCreateRequest("test", "test", "test"))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    void createUserWithDefaultError() {
        when(validator.validate(any(UserCreateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(Mono.error(new RuntimeException("Unexpected error")));

        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new UserCreateRequest("test", "test", "test"))
                .exchange()
                .expectStatus().is5xxServerError();
    }

    @Test
    void updateUserSuccessfully() {
        UserUpdateRequest updateRequest = new UserUpdateRequest("updateduser", "updated@example.com", "password");
        UserResponse userResponse = new UserResponse("1", "updateduser", "updated@example.com", "SOCIO", null);

        when(validator.validate(any(UserUpdateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.updateUser(anyString(), any(UserUpdateRequest.class))).thenReturn(Mono.just(userResponse));

        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody(UserResponse.class);
    }

    @Test
    void updateUserNotFound() {
        UserUpdateRequest updateRequest = new UserUpdateRequest("updateduser", "updated@example.com", "password");
        when(validator.validate(any(UserUpdateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.updateUser(anyString(), any(UserUpdateRequest.class))).thenReturn(Mono.error(new UserNotFoundException("User not found")));

        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void updateUserDuplicateEmail() {
        UserUpdateRequest updateRequest = new UserUpdateRequest("updateduser", "updated@example.com", "password");
        when(validator.validate(any(UserUpdateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.updateUser(anyString(), any(UserUpdateRequest.class))).thenReturn(Mono.error(new DuplicateEmailException("Email in use")));

        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    void updateUserDuplicateUsername() {
        UserUpdateRequest updateRequest = new UserUpdateRequest("updateduser", "updated@example.example.com", "password");
        when(validator.validate(any(UserUpdateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.updateUser(anyString(), any(UserUpdateRequest.class))).thenReturn(Mono.error(new DuplicateUsernameException("Username in use")));

        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    void updateUserInvalidCredentials() {
        UserUpdateRequest updateRequest = new UserUpdateRequest("u", "e", "password");
        when(validator.validate(any(UserUpdateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.updateUser(anyString(), any(UserUpdateRequest.class))).thenReturn(Mono.error(new InvalidCredentialsException("Invalid credentials")));

        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void updateUserWithMalformedJsonShouldReturnBadRequest() {
        webTestClient.put().uri("/users/44a31f39-bd7e-48a3-975a-1297ea0914fc")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue("{ \"username\": \"test\" }"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void updateUserWithEmptyBodyShouldReturnBadRequest() {
        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void updateUserWithWrongBodyTypeShouldReturnBadRequest() {
        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue("[]"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void updateUserUnhandledError() {
        UserUpdateRequest updateRequest = new UserUpdateRequest("user", "email@test.com", "password");
        when(validator.validate(any(UserUpdateRequest.class))).thenReturn(Collections.emptySet());
        when(userService.updateUser(anyString(), any(UserUpdateRequest.class))).thenReturn(Mono.error(new RuntimeException("Unhandled error")));

        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().is5xxServerError();
    }

    @Test
    void deleteUserSuccessfully() {
        when(userService.deleteUser("1")).thenReturn(Mono.empty());

        webTestClient.delete().uri("/users/1")
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void deleteUserNotFound() {
        when(userService.deleteUser("1")).thenReturn(Mono.error(new UserNotFoundException("User not found")));

        webTestClient.delete().uri("/users/1")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void testCreateUserWebExchangeBindException() {
        UserCreateRequest invalidRequest = new UserCreateRequest("", "invalid-email", "short");

        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class)
                .value(Matchers.containsString("Invalid request that resulted in a null value from the service."));
    }

    @Test
    void testCreateUserDecodingException() {
        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue("invalid json"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class)
                .value(Matchers.containsString("Failed to read HTTP message"));
    }

    @Test
    void testCreateUserHttpMessageNotReadableException() {
        webTestClient.post().uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue("{ \"username\": \"\" }")) // Incomplete JSON
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class)
                .value(Matchers.containsString("Invalid request that resulted in a null value from the service."));
    }

    @Test
    void testUpdateUserWebExchangeBindException() {
        UserUpdateRequest invalidRequest = new UserUpdateRequest("", "invalid-email", "short");

        webTestClient.put().uri("/users/123")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class)
                .value(Matchers.containsString("Invalid request that resulted in a null value from the service."));
    }

    @Test
    void testUpdateUserDecodingException() {
        webTestClient.put().uri("/users/123")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue("invalid json"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class)
                .value(Matchers.containsString("Failed to read HTTP message"));
    }

    @Test
    void testUpdateUserHttpMessageNotReadableException() {
        webTestClient.put().uri("/users/123")
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue("{ \"username\": \"\" }"))  // Incomplete JSON
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class)
                .value(Matchers.containsString("Invalid request that resulted in a null value from the service."));
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateUserWithInvalidData() {
        UserUpdateRequest updateRequest = new UserUpdateRequest("", "updated@example.com", "password");
        ConstraintViolation<UserUpdateRequest> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("username");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must not be empty");
        Set<ConstraintViolation<UserUpdateRequest>> violations = Set.of(violation);
        when(validator.validate(any(UserUpdateRequest.class))).thenReturn(violations);

        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class)
                .isEqualTo("username: must not be empty");
    }

    @Test
    void updateUserWithAllFieldsNull() {
        UserUpdateRequest updateRequest = new UserUpdateRequest(null, null, null);

        webTestClient.put().uri("/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(String.class)
                .value(Matchers.containsString("At least one field must be provided for update."));
    }
}
