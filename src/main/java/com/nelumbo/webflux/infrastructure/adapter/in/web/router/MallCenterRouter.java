package com.nelumbo.webflux.infrastructure.adapter.in.web.router;

import com.nelumbo.webflux.infrastructure.adapter.in.web.handler.MallCenterHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class MallCenterRouter {

    private static final String PATH = "/mall-center";
    private static final String ID = "/{id}";

    @Bean
    public RouterFunction<ServerResponse> mallCenterRoutes(MallCenterHandler handler) {
        return RouterFunctions.route()
                .GET(PATH + "/", handler::getAll)
                .GET(PATH + ID, handler::getById)
                .POST(PATH + "/", handler::create)
                .PUT(PATH + ID, handler::update)
                .DELETE(PATH + ID, handler::delete)
                .build();
    }
}
