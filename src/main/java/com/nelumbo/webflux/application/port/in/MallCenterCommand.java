package com.nelumbo.webflux.application.port.in;

public record MallCenterCommand(String name, String address, Long capacityLocals, String userId) {
}
