package com.nelumbo.webflux.handler;

import com.nelumbo.webflux.dto.request.UserCreateRequest;
import com.nelumbo.webflux.dto.request.UserUpdateRequest;
import com.nelumbo.webflux.dto.response.UserResponse;
import com.nelumbo.webflux.entity.User;
import com.nelumbo.webflux.service.UserService;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.net.URI;

@Component
@RequiredArgsConstructor
public class UserHandler {

    private final UserService userService;
    private final Validator validator;

    public Mono<ServerResponse> getAllUsers(ServerRequest request) {
        return ServerResponse.ok().body(userService.getAll(), UserResponse.class);
    }

    public Mono<ServerResponse> getUserId(ServerRequest request) {
        String id = request.pathVariable("id");
        return ServerResponse.ok().body(userService.getById(id), UserResponse.class);
    }

    public Mono<ServerResponse> createUser(ServerRequest request) {
        Mono<UserCreateRequest> userRequestMono = request.bodyToMono(UserCreateRequest.class);

        return userRequestMono.flatMap(user -> {
            var violations = validator.validate(user);
            if (!violations.isEmpty()) {
                return Mono.error(new org.springframework.web.bind.support.WebExchangeBindException(request.exchange().getRequiredAttribute("org.springframework.web.reactive.function.server.RouterFunctions.REQUEST_ATTRIBUTE"), new org.springframework.validation.BeanPropertyBindingResult(user, "userCreateRequest")));
            }
            return userService.createUser(user)
                    .flatMap(createdUser -> ServerResponse.created(URI.create("/user/" + createdUser.getId()))
                            .bodyValue(createdUser));
        });
    }

    public Mono<ServerResponse> updateUser(ServerRequest request) {
        String id = request.pathVariable("id");
        Mono<UserUpdateRequest> userRequestMono = request.bodyToMono(UserUpdateRequest.class);

        return userRequestMono.flatMap(userUpdateRequest -> {
            var violations = validator.validate(userUpdateRequest);
            if (!violations.isEmpty()) {
                return Mono.error(new org.springframework.web.bind.support.WebExchangeBindException(request.exchange().getRequiredAttribute("org.springframework.web.reactive.function.server.RouterFunctions.REQUEST_ATTRIBUTE"), new org.springframework.validation.BeanPropertyBindingResult(userUpdateRequest, "userUpdateRequest")));
            }

            User user = new User();
            user.setUsername(userUpdateRequest.getUsername());
            user.setEmail(userUpdateRequest.getEmail());
            user.setPassword(userUpdateRequest.getPassword());

            return userService.updateUser(id, user)
                    .flatMap(updatedUser -> ServerResponse.ok().bodyValue(updatedUser));
        });
    }

    public Mono<ServerResponse> deleteUser(ServerRequest request) {
        String id = request.pathVariable("id");
        return userService.deleteUser(id)
                .then(ServerResponse.noContent().build());
    }
}
