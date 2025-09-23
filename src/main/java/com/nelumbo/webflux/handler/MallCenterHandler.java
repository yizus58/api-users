package com.nelumbo.webflux.handler;

import com.nelumbo.webflux.dto.MallCenterResponse;
import com.nelumbo.webflux.service.MallCenterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import jakarta.validation.Validator;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class MallCenterHandler {

    private final Validator validator;
    private final MallCenterService mallCenterService;

    public Mono<ServerResponse> getAllMallCenters() {
        return ServerResponse.ok().body(mallCenterService.getAll(), MallCenterResponse.class);
    }
}
