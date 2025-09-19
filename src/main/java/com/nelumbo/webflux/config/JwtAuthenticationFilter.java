package com.nelumbo.webflux.config;

import com.nelumbo.webflux.config.security.JwtService;
import com.nelumbo.webflux.entity.User;
import com.nelumbo.webflux.exception.exceptions.JwtProcessingException;
import com.nelumbo.webflux.exception.exceptions.TokenExpiredException;
import com.nelumbo.webflux.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger loggers = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository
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
                    .onErrorResume(RuntimeException.class, e -> {
                        if (e instanceof TokenExpiredException) {
                            return Mono.error(new JwtProcessingException(e.getMessage(), HttpStatus.UNAUTHORIZED));
                        }
                        if (isSignatureError(e)) {
                            return Mono.error(new JwtProcessingException("Token JWT inválido o firma no válida", HttpStatus.UNAUTHORIZED));
                        } else {
                            return Mono.error(new JwtProcessingException("Error al procesar token JWT", HttpStatus.INTERNAL_SERVER_ERROR));
                        }
                    });

            Mono<User> userMono = uidMono
                    .flatMap(username -> userRepository.findById(username))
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
                    .onErrorResume(JwtProcessingException.class, e -> {
                        return writeErrorResponse(exchange, e.getStatus(), e.getMessage());
                    });
        }
        return chain.filter(exchange);
    }

    private Mono<Void> writeErrorResponse(ServerWebExchange exchange, HttpStatus status, String errorMessage) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(errorMessage.getBytes(StandardCharsets.UTF_8))));
    }

    private boolean isSignatureError(Exception e) {
        String message = e.getMessage();
        return message.contains("JWT signature does not match") || 
               message.contains("signature") || 
               message.contains("SignatureException");
    }
}
