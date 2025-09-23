package com.nelumbo.webflux.service;

import com.nelumbo.webflux.dto.request.LoginRequest;
import com.nelumbo.webflux.dto.response.UserLoginResponse;
import reactor.core.publisher.Mono;

public interface AuthService {
    Mono<UserLoginResponse> login(LoginRequest loginRequest);
}
