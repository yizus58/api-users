package com.nelumbo.webflux.services.impl;

import com.nelumbo.webflux.dto.request.LoginRequest;
import com.nelumbo.webflux.dto.response.UserLoginResponse;
import com.nelumbo.webflux.service.UserService;
import com.nelumbo.webflux.services.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserService userService;

    @Override
    public Mono<UserLoginResponse> login(LoginRequest loginRequest) {
        return userService.login(loginRequest);
    }
}
