package com.nelumbo.webflux.router;

import com.nelumbo.webflux.constant.ErrorConstants;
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
                .GET(PATH + "/", request -> handler.getAllUsers())
                .GET(PATH + "/reactive", request -> handler.getAllUsersReactive())
                .GET(PATH + ErrorConstants.ID_ROUTE, handler::getUserId)
                .POST(PATH + "/", handler::createUser)
                .PUT(PATH + ErrorConstants.ID_ROUTE, handler::updateUser)
                .DELETE(PATH + ErrorConstants.ID_ROUTE, handler::deleteUser)
                .build();
    }
}
