package com.nelumbo.webflux.controller;


import com.nelumbo.webflux.dto.request.UserCreateRequest;
import com.nelumbo.webflux.dto.response.UserResponse;
import com.nelumbo.webflux.entity.User;
import com.nelumbo.webflux.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/")
    public Flux< UserResponse > getAll() {
        return userService.getAll();
    }

    @GetMapping("/{id}")
    public Mono<UserResponse> getById( @PathVariable String id) {
        return userService.getById(id);
    }

    @PostMapping("/")
    public Mono<UserResponse> save(@Valid @RequestBody UserCreateRequest user) {
        return userService.createUser(user);
    }

    @PutMapping("/{id}")
    public Mono<UserResponse> updateUser(@PathVariable String id, @RequestBody User user) {
        return userService.updateUser(id, user);
    }

    @DeleteMapping("/{id}")
    public Mono<Void> deleteUser(@PathVariable String id) {
        return userService.deleteUser(id);
    }
}
