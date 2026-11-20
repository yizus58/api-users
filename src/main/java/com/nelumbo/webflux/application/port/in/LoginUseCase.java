package com.nelumbo.webflux.application.port.in;

import reactor.core.publisher.Mono;

public interface LoginUseCase {
    Mono<LoginResult> login(LoginCommand command);
}
