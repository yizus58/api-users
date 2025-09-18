package com.nelumbo.webflux.service;

import com.nelumbo.webflux.dto.request.LoginRequest;
import com.nelumbo.webflux.dto.request.UserCreateRequest;
import com.nelumbo.webflux.dto.request.UserUpdateRequest;
import com.nelumbo.webflux.dto.response.UserLoginResponse;
import com.nelumbo.webflux.dto.response.UserResponse;
import com.nelumbo.webflux.entity.User;
import com.nelumbo.webflux.exception.exceptions.DuplicateEmailException;
import com.nelumbo.webflux.exception.exceptions.DuplicateUsernameException;
import com.nelumbo.webflux.exception.exceptions.InvalidCredentialsException;
import com.nelumbo.webflux.exception.exceptions.UserNotFoundException;
import com.nelumbo.webflux.mapper.UserMapper;
import com.nelumbo.webflux.repository.UserRepository;
import com.nelumbo.webflux.config.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public Flux<UserResponse> getAll() {
        return userRepository.findAll().map(userMapper::toResponse);
    }

    public Mono<UserResponse> getById(String id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new UserNotFoundException("No se encontro el usuario")))
                .map(userMapper::toResponse);
    }

    public Mono<UserResponse> createUser(UserCreateRequest userCreateRequest) {
        return userRepository.findByEmail(userCreateRequest.getEmail())
                .flatMap(existingUser -> Mono.error(new DuplicateEmailException("El email " + userCreateRequest.getEmail() + " ya está registrado")))
                .then(userRepository.findByUsername(userCreateRequest.getUsername()))
                .flatMap(existingUser -> Mono.error(new DuplicateUsernameException("El nombre de usuario " + userCreateRequest.getUsername() + " ya está registrado")))
                .then(Mono.defer(() -> {
                    User user = userMapper.toEntity(userCreateRequest);
                    user.setPassword(passwordEncoder.encode(user.getPassword()));
                    return userRepository.save(user)
                            .map(userMapper::toResponse);
                }));
    }

    public Mono<UserResponse> updateUser(String id, UserUpdateRequest userUpdateRequest) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new UserNotFoundException("No se encontro el usuario")))
                .flatMap(existingUser -> validateEmailUniqueness(id, userUpdateRequest.getEmail(), existingUser))
                .flatMap(userAfterEmailCheck -> validateUsernameUniqueness(id, userUpdateRequest.getUsername(), userAfterEmailCheck))
                .flatMap(userToUpdate -> {
                    System.out.println("Actualizando usuario: " + userToUpdate.getUsername());

                    userToUpdate.setUsername(userUpdateRequest.getUsername());
                    userToUpdate.setEmail(userUpdateRequest.getEmail());
                    if (userUpdateRequest.getPassword() != null && !userUpdateRequest.getPassword().isEmpty()) {
                        System.out.println("Contraseña actualizada");
                        userToUpdate.setPassword(passwordEncoder.encode(userUpdateRequest.getPassword()));
                    }
                    System.out.println("Usuario actualizado");
                    return userRepository.save(userToUpdate);
                })
                .map(userMapper::toResponse);
    }

    private Mono<User> validateEmailUniqueness(String userId, String email, User existingUser) {
        System.out.println("Validando email de usuario: " + email);
        return userRepository.findByEmail(email)
                .filter(foundUser -> !foundUser.getId().equals(userId))
                .flatMap(duplicateUser -> Mono.<User>error(new DuplicateEmailException("El email " + email + " ya está registrado")))
                .switchIfEmpty(Mono.just(existingUser))
                .cast(User.class);
    }

    private Mono<User> validateUsernameUniqueness(String userId, String username, User existingUser) {
        System.out.println("Validando nombre de usuario: " + username);
        return userRepository.findByUsername(username)
                .filter(foundUser -> !foundUser.getId().equals(userId))
                .flatMap(duplicateUser -> Mono.<User>error(new DuplicateUsernameException("El nombre de usuario " + username + " ya está registrado")))
                .switchIfEmpty(Mono.just(existingUser))
                .cast(User.class);
    }

    public Mono<Void> deleteUser(String id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new UserNotFoundException("No se encontro el usuario")))
                .flatMap(existingUser -> userRepository.deleteById(id));
    }

    public Mono<UserLoginResponse> login(LoginRequest loginRequest) {
        return userRepository.findByEmail(loginRequest.getEmail())
                .switchIfEmpty(Mono.error(new UserNotFoundException("No se encontro el usuario")))
                .flatMap(user -> {

                    if (passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
                        Map<String, Object> claims = new HashMap<>();
                        claims.put("role", user.getRole());
                        claims.put("email", user.getEmail());
                        claims.put("uid", user.getId());

                        String token = jwtService.generateToken(user.getUsername(), claims);

                        return Mono.just(new UserLoginResponse(
                                user.getId(),
                                user.getUsername(),
                                user.getEmail(),
                                user.getRole(),
                                "Bearer",
                                token
                        ));
                    } else {
                        return Mono.error(new InvalidCredentialsException("Credenciales incorrectas"));
                    }
                });
    }
}
