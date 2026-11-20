package com.nelumbo.webflux.infrastructure.config.security;

import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.model.User;
import com.nelumbo.webflux.infrastructure.adapter.out.security.JwtService;
import com.nelumbo.webflux.infrastructure.exception.JwtProcessingException;
import com.nelumbo.webflux.infrastructure.exception.TokenExpiredException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Authenticates "Authorization: Bearer &lt;jwt&gt;". The user must still exist, and its authority is the
 * role currently stored in the database (not the one copied into the token at login), so demoting or
 * deleting a user takes effect immediately. Errors are signalled and rendered by GlobalExceptionHandler.
 */
public class JwtAuthenticationFilter implements WebFilter {

    static final String INVALID_TOKEN = "Token JWT inválido o firma no válida";
    static final String USER_NOT_FOUND = "Usuario no encontrado";
    private static final String BEARER = "Bearer ";

    private final JwtService jwtService;
    private final UserRepositoryPort userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepositoryPort userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String header = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER)) {
            return chain.filter(exchange);
        }
        String jwt = header.substring(BEARER.length());
        return Mono.fromCallable(() -> jwtService.extractUid(jwt))
                .onErrorMap(e -> !(e instanceof JwtProcessingException), JwtAuthenticationFilter::toJwtError)
                .filter(uid -> uid != null && !uid.isBlank())
                .switchIfEmpty(Mono.error(() -> new JwtProcessingException(INVALID_TOKEN, HttpStatus.UNAUTHORIZED)))
                .flatMap(userRepository::findById)
                .switchIfEmpty(Mono.error(() -> new JwtProcessingException(USER_NOT_FOUND, HttpStatus.FORBIDDEN)))
                .flatMap(user -> chain.filter(exchange)
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(authenticationFor(user))));
    }

    private static UsernamePasswordAuthenticationToken authenticationFor(User user) {
        List<SimpleGrantedAuthority> authorities = user.getRole() == null
                ? List.of()
                : List.of(new SimpleGrantedAuthority(user.getRole()));
        UsernamePasswordAuthenticationToken token =
                new UsernamePasswordAuthenticationToken(user.getUsername(), null, authorities);
        token.setDetails(new AuthenticatedUser(user.getId(), user.getUsername(), user.getRole()));
        return token;
    }

    private static JwtProcessingException toJwtError(Throwable e) {
        if (e instanceof TokenExpiredException) {
            return new JwtProcessingException(e.getMessage(), HttpStatus.UNAUTHORIZED);
        }
        // Bad signature, malformed or otherwise unparseable token: the client's fault, not a server error.
        return new JwtProcessingException(INVALID_TOKEN, HttpStatus.UNAUTHORIZED);
    }
}
