package com.nelumbo.webflux.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Table;

import java.util.UUID;

@Data
@AllArgsConstructor
@Table(value = "mall_centers")
public class MallCenter implements Persistable<String> {

    @Id
    private String id;

    private String name;

    private String address;

    private Long capacityLocals;

    private String userId;

    @Transient
    private boolean isNew = true;

    public MallCenter() {
        this.id = UUID.randomUUID().toString();
        this.isNew = true;
    }

    public MallCenter(String name, String address, Long capacityLocals, String userId) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.address = address;
        this.capacityLocals = capacityLocals;
        this.userId = userId;
        this.isNew = true;
    }

    @Override
    public boolean isNew() {
        return this.isNew;
    }

    public MallCenter setAsNotNew() {
        this.isNew = false;
        return this;
    }
}
