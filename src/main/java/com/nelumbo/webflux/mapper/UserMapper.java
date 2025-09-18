package com.nelumbo.webflux.mapper;

import com.nelumbo.webflux.dto.request.UserCreateRequest;
import com.nelumbo.webflux.dto.response.UserResponse;
import com.nelumbo.webflux.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public abstract class UserMapper {

    @Mapping(target = "role", constant = "SOCIO")
    @Mapping(target = "id", ignore = true)
    public abstract User toEntity(UserCreateRequest dto);
    
    public abstract UserResponse toResponse(User user);
}
