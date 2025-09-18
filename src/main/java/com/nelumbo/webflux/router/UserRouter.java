package com.nelumbo.webflux.router;

import com.nelumbo.webflux.handler.UserHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class UserRouter {

    private static final String PATH = "/user";

    @Bean
    public RouterFunction<ServerResponse> routerUser(UserHandler handler) {
        return RouterFunctions.route()
                .GET(PATH, handler::getAllUsers)
                .GET(PATH + "/", handler::getAllUsers)
                .GET(PATH + "/{id}", handler::getUserId)
                .POST(PATH + "/", handler::createUser)
                .POST(PATH + "/", handler::createUser)
                .PUT(PATH + "/{id}", handler::updateUser)
                .DELETE(PATH + "/{id}", handler::deleteUser)
                .build();
    }
}
