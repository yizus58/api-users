package com.nelumbo.webflux.service;

import com.nelumbo.webflux.config.security.JwtService;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private MallCenterRepository mallCenterRepository;

    @Mock
    private MallCenterMapper mallCenterMapper;

    @InjectMocks
    private UserService userService;

    @Test
    void testGetAll() {
        User user = new User();
        UserResponse userResponse = new UserResponse();
        when(userRepository.findAll()).thenReturn(Flux.just(user));
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        StepVerifier.create(userService.getAll())
                .expectNext(userResponse)
                .verifyComplete();
    }

    @Test
    void testGetById_whenUserExists() {
        String userId = "1";
        User user = new User();
        UserResponse userResponse = new UserResponse();
        when(userRepository.findById(userId)).thenReturn(Mono.just(user));
        when(userMapper.toResponse(user)).thenReturn(userResponse);
        when(mallCenterRepository.findByUserId(userId)).thenReturn(Flux.empty());

        StepVerifier.create(userService.getById(userId))
                .expectNext(userResponse)
                .verifyComplete();
    }

    @Test
    void testGetById_whenUserNotFound() {
        String userId = "1";
        when(userRepository.findById(userId)).thenReturn(Mono.empty());

        StepVerifier.create(userService.getById(userId))
                .expectError(UserNotFoundException.class)
                .verify();
    }

    @Test
    void testCreateUser_whenEmailAndUsernameAreUnique() {
        UserCreateRequest request = new UserCreateRequest();
        request.setEmail("test@test.com");
        request.setUsername("testuser");
        request.setPassword("password");

        User user = new User();
        user.setPassword("encodedPassword");
        UserResponse userResponse = new UserResponse();

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Mono.empty());
        when(userRepository.findByUsername(request.getUsername())).thenReturn(Mono.empty());
        when(userMapper.toEntity(request)).thenReturn(user);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(user)).thenReturn(Mono.just(user));
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        StepVerifier.create(userService.createUser(request))
                .expectNext(userResponse)
                .verifyComplete();
    }

    @Test
    void testCreateUser_whenEmailIsDuplicate() {
        UserCreateRequest request = new UserCreateRequest();
        request.setEmail("test@test.com");

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Mono.just(new User()));

        StepVerifier.create(userService.createUser(request))
                .expectError(DuplicateEmailException.class)
                .verify();
    }

    @Test
    void testCreateUser_whenUsernameIsDuplicate() {
        UserCreateRequest request = new UserCreateRequest();
        request.setEmail("test@test.com");
        request.setUsername("testuser");

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Mono.empty());
        when(userRepository.findByUsername(request.getUsername())).thenReturn(Mono.just(new User()));

        StepVerifier.create(userService.createUser(request))
                .expectError(DuplicateUsernameException.class)
                .verify();
    }

    @Test
    void testUpdateUser_whenUserExistsAndDataIsUnique() {
        String userId = "1";
        UserUpdateRequest request = new UserUpdateRequest();
        request.setEmail("new@test.com");
        request.setUsername("newuser");
        request.setPassword("newpassword");

        User existingUser = new User();
        existingUser.setId(userId);

        User updatedUser = new User();
        UserResponse userResponse = new UserResponse();

        when(userRepository.findById(userId)).thenReturn(Mono.just(existingUser));
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Mono.empty());
        when(userRepository.findByUsername(request.getUsername())).thenReturn(Mono.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(Mono.just(updatedUser));
        when(userMapper.toResponse(updatedUser)).thenReturn(userResponse);

        StepVerifier.create(userService.updateUser(userId, request))
                .expectNext(userResponse)
                .verifyComplete();
    }

    @Test
    void testUpdateUser_whenUserNotFound() {
        String userId = "1";
        UserUpdateRequest request = new UserUpdateRequest();

        when(userRepository.findById(userId)).thenReturn(Mono.empty());

        StepVerifier.create(userService.updateUser(userId, request))
                .expectError(UserNotFoundException.class)
                .verify();
    }

    @Test
    void testDeleteUser_whenUserExists() {
        String userId = "1";
        User user = new User();
        when(userRepository.findById(userId)).thenReturn(Mono.just(user));
        when(userRepository.deleteById(userId)).thenReturn(Mono.empty());

        StepVerifier.create(userService.deleteUser(userId))
                .verifyComplete();
    }

    @Test
    void testDeleteUser_whenUserNotFound() {
        String userId = "1";
        when(userRepository.findById(userId)).thenReturn(Mono.empty());

        StepVerifier.create(userService.deleteUser(userId))
                .expectError(UserNotFoundException.class)
                .verify();
    }

    @Test
    void testLogin_whenCredentialsAreValid() {
        LoginRequest request = new LoginRequest("test@test.com", "password");
        User user = new User();
        user.setId("1");
        user.setUsername("testuser");
        user.setEmail("test@test.com");
        user.setRole("USER");
        user.setPassword("encodedPassword");

        Map<String, Object> claims = new HashMap<>();
        claims.put("role", user.getRole());
        claims.put("email", user.getEmail());
        claims.put("uid", user.getId());

        String token = "jwt-token";

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Mono.just(user));
        when(passwordEncoder.matches(request.getPassword(), user.getPassword())).thenReturn(true);
        when(jwtService.generateToken(user.getUsername(), claims)).thenReturn(token);

        UserLoginResponse expectedResponse = new UserLoginResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                "Bearer",
                token
        );

        StepVerifier.create(userService.login(request))
                .expectNextMatches(response -> response.getAccessToken().equals(token))
                .verifyComplete();
    }

    @Test
    void testLogin_whenUserNotFound() {
        LoginRequest request = new LoginRequest("test@test.com", "password");
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Mono.empty());

        StepVerifier.create(userService.login(request))
                .expectError(UserNotFoundException.class)
                .verify();
    }

    @Test
    void testLogin_whenInvalidCredentials() {
        LoginRequest request = new LoginRequest("test@test.com", "password");
        User user = new User();
        user.setPassword("encodedPassword");

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Mono.just(user));
        when(passwordEncoder.matches(request.getPassword(), user.getPassword())).thenReturn(false);

        StepVerifier.create(userService.login(request))
                .expectError(InvalidCredentialsException.class)
                .verify();
    }
}
