package com.nelumbo.webflux.domain.model;

import java.util.UUID;

/** A mall center ("centro comercial") owned by a user. */
public record MallCenter(String id, String name, String address, Long capacityLocals, String userId) {

    public static MallCenter create(String name, String address, Long capacityLocals, String userId) {
        return new MallCenter(UUID.randomUUID().toString(), name, address, capacityLocals, userId);
    }

    public boolean isOwnedBy(String ownerId) {
        return userId != null && userId.equals(ownerId);
    }

    public MallCenter update(String newName, String newAddress, Long newCapacityLocals, String newUserId) {
        return new MallCenter(id, newName, newAddress, newCapacityLocals, newUserId);
    }
}
