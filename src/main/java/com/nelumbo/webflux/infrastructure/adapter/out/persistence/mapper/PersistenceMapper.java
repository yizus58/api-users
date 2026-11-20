package com.nelumbo.webflux.infrastructure.adapter.out.persistence.mapper;

import com.nelumbo.webflux.domain.model.MallCenter;
import com.nelumbo.webflux.domain.model.User;
import com.nelumbo.webflux.infrastructure.adapter.out.persistence.entity.MallCenterEntity;
import com.nelumbo.webflux.infrastructure.adapter.out.persistence.entity.UserEntity;

public final class PersistenceMapper {

    private PersistenceMapper() {
    }

    public static User toDomain(UserEntity entity) {
        return new User(entity.getId(), entity.getUsername(), entity.getEmail(), entity.getPassword(), entity.getRole());
    }

    public static UserEntity toEntity(User user) {
        return new UserEntity(user.getId(), user.getUsername(), user.getPasswordHash(), user.getEmail(), user.getRole());
    }

    public static MallCenter toDomain(MallCenterEntity entity) {
        return new MallCenter(entity.getId(), entity.getName(), entity.getAddress(), entity.getCapacityLocals(), entity.getUserId());
    }

    public static MallCenterEntity toEntity(MallCenter mallCenter) {
        return new MallCenterEntity(mallCenter.id(), mallCenter.name(), mallCenter.address(),
                mallCenter.capacityLocals(), mallCenter.userId());
    }
}
