package com.nelumbo.webflux.infrastructure.adapter.out.security;

import com.nelumbo.webflux.application.port.out.TokenProviderPort;
import com.nelumbo.webflux.infrastructure.adapter.out.security.JwtService;
import com.nelumbo.webflux.domain.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/** Issues the same token as before: subject = username, claims role, email and uid. */
@Component
@RequiredArgsConstructor
public class JwtTokenProviderAdapter implements TokenProviderPort {

    private final JwtService jwtService;

    @Override
    public String issueAccessToken(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", user.getRole());
        claims.put("email", user.getEmail());
        claims.put("uid", user.getId());
        return jwtService.generateToken(user.getUsername(), claims);
    }
}
