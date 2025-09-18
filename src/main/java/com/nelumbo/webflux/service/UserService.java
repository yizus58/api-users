package com.nelumbo.webflux.service;

import com.nelumbo.webflux.dto.request.UserCreateRequest;
import com.nelumbo.webflux.dto.response.UserResponse;
import com.nelumbo.webflux.entity.User;
import com.nelumbo.webflux.exception.exceptions.DuplicateEmailException;
import com.nelumbo.webflux.exception.exceptions.DuplicateUsernameException;
import com.nelumbo.webflux.mapper.UserMapper;
import com.nelumbo.webflux.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public Flux<UserResponse> getAll() {
        return userRepository.findAll().map(userMapper::toResponse);
    }

    public Mono<UserResponse> getById(String id) {
        return userRepository.findById(id).map(userMapper::toResponse);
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

    public Mono<UserResponse> updateUser(String id, User user) {
        return userRepository.save(new User(id, user.getUsername(), user.getPassword(), user.getEmail(), user.getRole(), false))
                .map(userMapper::toResponse);
    }

    public Mono<Void> deleteUser(String id) {
        return userRepository.deleteById(id);
    }
}
