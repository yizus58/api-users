package com.nelumbo.webflux.service;

import com.nelumbo.webflux.config.security.JwtService;
import com.nelumbo.webflux.constant.ErrorConstants;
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
import com.nelumbo.webflux.mapper.MallCenterMapper;
import com.nelumbo.webflux.mapper.UserMapper;
import com.nelumbo.webflux.repository.MallCenterRepository;
import com.nelumbo.webflux.repository.UserRepository;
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
    private final MallCenterRepository mallCenterRepository;
    private final MallCenterMapper mallCenterMapper;

    public Flux<UserResponse> getAll() {
        return userRepository.findAll().map(userMapper::toResponse);
    }

    public Mono<UserResponse> getById(String id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new UserNotFoundException(ErrorConstants.USER_NOT_FOUND)))
                .flatMap(user -> {
                    UserResponse userResponse = userMapper.toResponse(user);
                    return mallCenterRepository.findByUserId(id)
                            .map(mallCenterMapper::toResponse)
                            .collectList()
                            .map(mallCenters -> {
                                userResponse.setMallCenters(mallCenters);
                                return userResponse;
                            });
                });
    }

    public Mono<UserResponse> createUser(UserCreateRequest userCreateRequest) {
        return userRepository.findByEmail(userCreateRequest.getEmail())
                .hasElement()
                .flatMap(emailExists -> {
                    if (Boolean.TRUE.equals(emailExists)) {
                        return Mono.error(new DuplicateEmailException("El email " + userCreateRequest.getEmail() + ErrorConstants.ALREADY_REAGISTER));
                    }
                    return userRepository.findByUsername(userCreateRequest.getUsername())
                            .hasElement()
                            .flatMap(usernameExists -> {
                                if (Boolean.TRUE.equals(usernameExists)) {
                                    return Mono.error(new DuplicateUsernameException("El nombre de usuario " + userCreateRequest.getUsername() + ErrorConstants.ALREADY_REAGISTER));
                                }
                                User user = userMapper.toEntity(userCreateRequest);
                                user.setPassword(passwordEncoder.encode(userCreateRequest.getPassword()));
                                return userRepository.save(user)
                                        .map(userMapper::toResponse);
                            });
                });
    }

    public Mono<UserResponse> updateUser(String id, UserUpdateRequest userUpdateRequest) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new UserNotFoundException(ErrorConstants.USER_NOT_FOUND)))
                .flatMap(existingUser -> validateEmailUniqueness(id, userUpdateRequest.getEmail(), existingUser))
                .flatMap(userAfterEmailCheck -> validateUsernameUniqueness(id, userUpdateRequest.getUsername(), userAfterEmailCheck))
                .flatMap(userToUpdate -> {

                    userToUpdate.setUsername(userUpdateRequest.getUsername());
                    userToUpdate.setEmail(userUpdateRequest.getEmail());
                    if (userUpdateRequest.getPassword() != null && !userUpdateRequest.getPassword().isEmpty()) {
                        userToUpdate.setPassword(passwordEncoder.encode(userUpdateRequest.getPassword()));
                    }
                    return userRepository.save(userToUpdate);
                })
                .map(userMapper::toResponse);
    }

    private Mono<User> validateEmailUniqueness(String userId, String email, User existingUser) {
        return userRepository.findByEmail(email)
                .filter(foundUser -> !foundUser.getId().equals(userId))
                .flatMap(duplicateUser -> Mono.<User>error(new DuplicateEmailException("El email " + email + ErrorConstants.ALREADY_REAGISTER)))
                .switchIfEmpty(Mono.just(existingUser))
                .cast(User.class);
    }

    private Mono<User> validateUsernameUniqueness(String userId, String username, User existingUser) {
        return userRepository.findByUsername(username)
                .filter(foundUser -> !foundUser.getId().equals(userId))
                .flatMap(duplicateUser -> Mono.<User>error(new DuplicateUsernameException("El nombre de usuario " + username + ErrorConstants.ALREADY_REAGISTER)))
                .switchIfEmpty(Mono.just(existingUser))
                .cast(User.class);
    }

    public Mono<Void> deleteUser(String id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new UserNotFoundException(ErrorConstants.USER_NOT_FOUND)))
                .flatMap(existingUser -> userRepository.deleteById(id));
    }

    public Mono<UserLoginResponse> login(LoginRequest loginRequest) {
        return userRepository.findByEmail(loginRequest.getEmail())
                .switchIfEmpty(Mono.error(new UserNotFoundException(ErrorConstants.USER_NOT_FOUND)))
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
