package com.nelumbo.webflux.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Application user. Immutable: every change returns a new instance.
 * The role is kept as the raw stored value so unexpected values in the database never break reads;
 * {@link Role} is used to interpret it.
 */
public final class User {

    private final String id;
    private final String username;
    private final String email;
    private final String passwordHash;
    private final String role;

    public User(String id, String username, String email, String passwordHash, String role) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    /** A user registered through the API: always a partner (SOCIO) with a fresh id. */
    public static User newPartner(String username, String email, String passwordHash) {
        return new User(UUID.randomUUID().toString(), username, email, passwordHash, Role.SOCIO.name());
    }

    public static User newAdmin(String username, String email, String passwordHash) {
        return new User(UUID.randomUUID().toString(), username, email, passwordHash, Role.ADMIN.name());
    }

    public User withProfile(String newUsername, String newEmail) {
        return new User(id, newUsername, newEmail, passwordHash, role);
    }

    public User withPasswordHash(String newPasswordHash) {
        return new User(id, username, email, newPasswordHash, role);
    }

    public boolean isAdmin() {
        return Role.ADMIN.matches(role);
    }

    public boolean hasId(String otherId) {
        return id != null && id.equals(otherId);
    }

    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return Objects.equals(id, other.id) && Objects.equals(username, other.username)
                && Objects.equals(email, other.email) && Objects.equals(passwordHash, other.passwordHash)
                && Objects.equals(role, other.role);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, username, email, passwordHash, role);
    }

    @Override
    public String toString() {
        return "User{id='" + id + "', username='" + username + "', role='" + role + "'}";
    }
}
