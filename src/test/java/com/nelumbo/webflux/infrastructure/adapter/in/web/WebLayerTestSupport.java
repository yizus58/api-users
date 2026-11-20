package com.nelumbo.webflux.infrastructure.adapter.in.web;

import com.nelumbo.webflux.application.port.in.LoginUseCase;
import com.nelumbo.webflux.application.port.in.ManageMallCentersUseCase;
import com.nelumbo.webflux.application.port.in.ManageUsersUseCase;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.application.port.in.Actor;
import com.nelumbo.webflux.domain.model.User;
import com.nelumbo.webflux.infrastructure.adapter.in.view.UsersViewHandler;
import com.nelumbo.webflux.infrastructure.adapter.in.web.error.GlobalExceptionHandler;
import com.nelumbo.webflux.infrastructure.adapter.in.web.handler.AuthHandler;
import com.nelumbo.webflux.infrastructure.adapter.in.web.handler.MallCenterHandler;
import com.nelumbo.webflux.infrastructure.adapter.in.web.handler.UserHandler;
import com.nelumbo.webflux.infrastructure.adapter.in.web.router.AuthRouter;
import com.nelumbo.webflux.infrastructure.adapter.in.web.router.MallCenterRouter;
import com.nelumbo.webflux.infrastructure.adapter.in.web.router.UserRouter;
import com.nelumbo.webflux.infrastructure.adapter.out.security.JwtService;
import com.nelumbo.webflux.infrastructure.config.security.CustomAuthenticationEntryPoint;
import com.nelumbo.webflux.infrastructure.config.security.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.Map;

import static org.mockito.Mockito.when;

/**
 * Real routers, handlers, validation, error handler, security config and JWT; only the use cases and the
 * user lookup done by the JWT filter are mocked.
 */
@WebFluxTest
// Test properties beat OS environment variables, so a developer's exported APP_SECURITY_JWT_SECRET cannot leak in.
@TestPropertySource(properties = "app.security.jwt.secret=" + WebLayerTestSupport.SIGNING_KEY)
@Import({AuthRouter.class, UserRouter.class, MallCenterRouter.class,
        AuthHandler.class, UserHandler.class, MallCenterHandler.class, UsersViewHandler.class,
        RequestValidator.class, GlobalExceptionHandler.class,
        SecurityConfig.class, CustomAuthenticationEntryPoint.class, JwtService.class})
public abstract class WebLayerTestSupport {

    protected static final String SIGNING_KEY = "test-only-signing-key-not-used-outside-tests-0123456789";
    protected static final User ADMIN = new User("admin-id", "admin", "admin@mail.com", "h", "ADMIN");
    protected static final User SOCIO = new User("socio-id", "socio", "socio@mail.com", "h", "SOCIO");
    protected static final Actor ADMIN_ACTOR = new Actor("admin-id", "ADMIN");
    protected static final Actor SOCIO_ACTOR = new Actor("socio-id", "SOCIO");

    @Autowired
    protected WebTestClient client;
    @Autowired
    protected JwtService jwtService;

    @MockBean
    protected LoginUseCase loginUseCase;
    @MockBean
    protected ManageUsersUseCase manageUsers;
    @MockBean
    protected ManageMallCentersUseCase manageMallCenters;
    @MockBean
    protected UserRepositoryPort userRepositoryPort;

    @BeforeEach
    void knownUsers() {
        when(userRepositoryPort.findById(ADMIN.getId())).thenReturn(Mono.just(ADMIN));
        when(userRepositoryPort.findById(SOCIO.getId())).thenReturn(Mono.just(SOCIO));
    }

    protected String tokenFor(User user) {
        return jwtService.generateToken(user.getUsername(),
                Map.of("uid", user.getId(), "role", user.getRole(), "email", user.getEmail()));
    }

    protected String adminToken() {
        return tokenFor(ADMIN);
    }

    protected String socioToken() {
        return tokenFor(SOCIO);
    }
}
