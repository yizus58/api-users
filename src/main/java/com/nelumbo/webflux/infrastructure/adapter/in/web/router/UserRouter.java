package com.nelumbo.webflux.infrastructure.adapter.in.web.router;

import com.nelumbo.webflux.infrastructure.adapter.in.view.UsersViewHandler;
import com.nelumbo.webflux.infrastructure.adapter.in.web.handler.UserHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class UserRouter {

    private static final String PATH = "/user";
    private static final String ID = "/{id}";

    @Bean
    public RouterFunction<ServerResponse> routerUser(UserHandler handler, UsersViewHandler viewHandler) {
        return RouterFunctions.route()
                .GET(PATH + "/", handler::getAll)
                .GET(PATH + "/reactive", viewHandler::render)
                .GET(PATH + ID, handler::getById)
                .POST(PATH + "/", handler::create)
                .PUT(PATH + ID, handler::update)
                .DELETE(PATH + ID, handler::delete)
                .build();
    }
}
