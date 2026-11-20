package com.nelumbo.webflux.infrastructure.adapter.out.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** Row of {@code users}. Inserts and updates are explicit (see the adapter), so no Persistable hack. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("users")
public class UserEntity {
    @Id
    private String id;
    private String username;
    private String password;
    private String email;
    private String role;
}
