package com.nelumbo.webflux.infrastructure.config.security;

import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.model.Role;
import com.nelumbo.webflux.infrastructure.adapter.out.security.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authorization.AuthorizationContext;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import reactor.core.publisher.Mono;

/**
 * Stateless JWT security (CSRF stays disabled: no cookies or sessions are used).
 * <ul>
 *   <li>{@code /auth/**} and the API docs are public.</li>
 *   <li>Creating ({@code POST /user/}) and deleting ({@code DELETE /user/{id}}) users requires ADMIN.</li>
 *   <li>Updating a user ({@code PUT /user/{id}}) requires ADMIN or being that user; otherwise any
 *       authenticated user could take over the admin account by changing its email/password.</li>
 *   <li>Everything else requires authentication.</li>
 * </ul>
 * The role is the one stored in {@code users.role}, read on every request by {@link JwtAuthenticationFilter}.
 */
@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
public class SecurityConfig {

    private static final String ADMIN = Role.ADMIN.name();

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http,
                                                         JwtService jwtService,
                                                         UserRepositoryPort userRepository,
                                                         CustomAuthenticationEntryPoint authenticationEntryPoint) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/auth/**", "/v3/**", "/swagger-ui/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/user", "/user/", "/user/reactive").hasAuthority(ADMIN)
                        .pathMatchers(HttpMethod.GET, "/user/{id}").access(SecurityConfig::adminOrSelf)
                        .pathMatchers(HttpMethod.POST, "/user", "/user/").hasAuthority(ADMIN)
                        .pathMatchers(HttpMethod.DELETE, "/user/*").hasAuthority(ADMIN)
                        .pathMatchers(HttpMethod.PUT, "/user/{id}").access(SecurityConfig::adminOrSelf)
                        .anyExchange().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(new JsonAccessDeniedHandler())
                )
                // Built here and not declared as a bean: a WebFilter bean would also run outside the security chain.
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userRepository), SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }

    private static Mono<AuthorizationDecision> adminOrSelf(Mono<Authentication> authentication,
                                                           AuthorizationContext context) {
        Object pathId = context.getVariables().get("id");
        return authentication
                .filter(Authentication::isAuthenticated)
                .map(auth -> auth.getAuthorities().stream().anyMatch(a -> ADMIN.equals(a.getAuthority()))
                        || (auth.getDetails() instanceof AuthenticatedUser user && user.id().equals(pathId)))
                .defaultIfEmpty(false)
                .map(AuthorizationDecision::new);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
