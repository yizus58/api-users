package com.nelumbo.webflux.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Table;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(value = "users")
public class User implements Persistable<String> {

    @Id
    private String id;

    private String username;

    private String password;

    private String email;

    private String role = "SOCIO";

    @Transient
    private boolean isNew = true;

    public User(String username, String password, String email, String role) {
        this.id = UUID.randomUUID().toString();
        this.username = username;
        this.password = password;
        this.email = email;
        this.role = role;
        this.isNew = true;
    }

    @Override
    public boolean isNew() {
        return this.isNew;
    }

    public User setAsNotNew() {
        this.isNew = false;
        return this;
    }
}
