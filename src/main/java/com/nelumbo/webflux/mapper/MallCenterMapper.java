package com.nelumbo.webflux.mapper;

import com.nelumbo.webflux.dto.request.MallCenterRequest;
import com.nelumbo.webflux.dto.response.MallCenterResponse;
import com.nelumbo.webflux.entity.MallCenter;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface MallCenterMapper {

    MallCenterMapper INSTANCE = Mappers.getMapper(MallCenterMapper.class);

    MallCenterResponse toResponse(MallCenter mallCenter);

    MallCenter toEntity(MallCenterRequest mallCenterRequest);
}
