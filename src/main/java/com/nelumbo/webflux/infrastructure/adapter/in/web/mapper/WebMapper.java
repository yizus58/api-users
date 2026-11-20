package com.nelumbo.webflux.infrastructure.adapter.in.web.mapper;

import com.nelumbo.webflux.application.port.in.CreateUserCommand;
import com.nelumbo.webflux.application.port.in.LoginCommand;
import com.nelumbo.webflux.application.port.in.LoginResult;
import com.nelumbo.webflux.application.port.in.MallCenterCommand;
import com.nelumbo.webflux.application.port.in.UpdateUserCommand;
import com.nelumbo.webflux.application.port.in.UserDetails;
import com.nelumbo.webflux.domain.model.MallCenter;
import com.nelumbo.webflux.domain.model.User;
import com.nelumbo.webflux.infrastructure.adapter.in.web.RequestValidationException;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.LoginRequest;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.MallCenterRequest;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.UserCreateRequest;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request.UserUpdateRequest;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.response.MallCenterResponse;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.response.UserLoginResponse;
import com.nelumbo.webflux.infrastructure.adapter.in.web.dto.response.UserResponse;

import java.util.Locale;

/** Converts between the HTTP DTOs (unchanged JSON contract) and the application's commands and models. */
public final class WebMapper {

    private static final String TOKEN_TYPE = "Bearer";

    private WebMapper() {
    }

    public static LoginCommand toCommand(LoginRequest request) {
        return new LoginCommand(request.getEmail(), request.getPassword());
    }

    public static CreateUserCommand toCommand(UserCreateRequest request) {
        return new CreateUserCommand(request.getUsername(), request.getEmail(), request.getPassword());
    }

    public static UpdateUserCommand toCommand(UserUpdateRequest request) {
        return new UpdateUserCommand(request.getUsername(), request.getEmail(), request.getPassword());
    }

    public static MallCenterCommand toCommand(MallCenterRequest request) {
        return new MallCenterCommand(request.getName(), request.getAddress(),
                parseCapacity(request.getCapacityLocals()), request.getUserId());
    }

    public static UserLoginResponse toResponse(LoginResult result) {
        User user = result.user();
        return new UserLoginResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole(),
                TOKEN_TYPE, result.accessToken());
    }

    /** Without mall centers: {@code "mall_centers": null}, as the list and write endpoints always returned. */
    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole(), null);
    }

    public static UserResponse toResponse(UserDetails details) {
        UserResponse response = toResponse(details.user());
        response.setMallCenters(details.mallCenters().stream().map(WebMapper::toResponse).toList());
        return response;
    }

    public static MallCenterResponse toResponse(MallCenter mallCenter) {
        return new MallCenterResponse(mallCenter.id(), mallCenter.name(), mallCenter.address(),
                mallCenter.capacityLocals(), mallCenter.userId());
    }

    /** Accepts "100" and, as before, a Java-style long literal such as "100L". */
    /** A positive whole number, optionally with a trailing "L" (e.g. "100" or "100L"), as clients already send. */
    static Long parseCapacity(String capacityLocals) {
        String value = capacityLocals.trim().toUpperCase(Locale.ROOT);
        if (!value.matches("\\d{1,18}L?")) {
            throw new RequestValidationException("capacityLocals: La capacityLocals debe ser un número entero");
        }
        long capacity = Long.parseLong(value.endsWith("L") ? value.substring(0, value.length() - 1) : value);
        if (capacity <= 0) {
            throw new RequestValidationException("capacityLocals: La capacityLocals debe ser mayor a 0");
        }
        return capacity;
    }
}
