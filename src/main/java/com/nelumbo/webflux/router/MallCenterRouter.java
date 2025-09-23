package com.nelumbo.webflux.router;

import com.nelumbo.webflux.handler.MallCenterHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class MallCenterRouter {

    private static final String PATH = "/mall-center";

    @Bean
    public RouterFunction<ServerResponse> mallCenterRoutes(MallCenterHandler handler) {
        return RouterFunctions.route()
                .GET(PATH + "/", request -> handler.getAllMallCenters())
                .build();
    }
}
