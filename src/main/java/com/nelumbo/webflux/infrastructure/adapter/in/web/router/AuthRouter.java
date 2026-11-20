package com.nelumbo.webflux.infrastructure.adapter.in.web.router;

import com.nelumbo.webflux.infrastructure.adapter.in.web.handler.AuthHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class AuthRouter {

    private static final String PATH = "/auth";

    @Bean
    public RouterFunction<ServerResponse> routerAuth(AuthHandler handler) {
        return RouterFunctions.route()
                .POST(PATH + "/login", handler::login)
                .build();
    }
}
