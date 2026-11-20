package com.nelumbo.webflux.infrastructure.config.security;

import com.nelumbo.webflux.infrastructure.adapter.out.security.JwtService;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.model.User;
import com.nelumbo.webflux.infrastructure.exception.JwtProcessingException;
import com.nelumbo.webflux.infrastructure.exception.TokenExpiredException;
import io.jsonwebtoken.SignatureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

@Component
public class JwtAuthenticationFilter implements WebFilter {

    private final JwtService jwtService;
    private final UserRepositoryPort userRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepositoryPort userRepository
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        String jwt = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            jwt = authHeader.substring(7);
            final String finalJwt = jwt;

            Mono<String> uidMono = Mono.fromCallable(() -> jwtService.extractUid(finalJwt))
                    .onErrorResume(e -> {
                        if (e instanceof TokenExpiredException) {
                            return Mono.error(new JwtProcessingException(e.getMessage(), HttpStatus.UNAUTHORIZED));
                        }
                        if (e instanceof SignatureException) {
                            return Mono.error(new JwtProcessingException("Token JWT inválido o firma no válida", HttpStatus.UNAUTHORIZED));
                        } else {
                            return Mono.error(new JwtProcessingException("Error al procesar token JWT", HttpStatus.INTERNAL_SERVER_ERROR));
                        }
                    });

            Mono<User> userMono = uidMono
                    .flatMap(userRepository::findById)
                    .switchIfEmpty(Mono.defer(() -> Mono.<User>error(new JwtProcessingException("Usuario no encontrado", HttpStatus.FORBIDDEN))));

            return userMono
                    .flatMap(user -> {
                        String role = jwtService.extractRole(finalJwt);
                        List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                                new SimpleGrantedAuthority(role)
                        );
                        UsernamePasswordAuthenticationToken authToken =
                                new UsernamePasswordAuthenticationToken(user.getUsername(), null, authorities);

                        return chain.filter(exchange)
                                .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(new SecurityContextImpl(authToken))));
                    })
                    .onErrorResume(JwtProcessingException.class, e -> writeErrorResponse(exchange, e.getStatus(), e.getMessage()));
        }
        return chain.filter(exchange);
    }

    private Mono<Void> writeErrorResponse(ServerWebExchange exchange, HttpStatus status, String errorMessage) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(errorMessage.getBytes(StandardCharsets.UTF_8))));
    }
}
