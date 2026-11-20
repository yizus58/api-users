package com.nelumbo.webflux.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void newPartner_isSocioWithGeneratedId() {
        User user = User.newPartner("ana", "ana@mail.com", "hash");

        assertThat(user.getId()).isNotBlank();
        assertThat(user.getRole()).isEqualTo("SOCIO");
        assertThat(user.isAdmin()).isFalse();
        assertThat(user.getPasswordHash()).isEqualTo("hash");
    }

    @Test
    void newAdmin_isAdmin() {
        assertThat(User.newAdmin("admin", "admin@mail.com", "hash").isAdmin()).isTrue();
    }

    @Test
    void unknownRoleValue_isNotAdmin() {
        assertThat(new User("1", "x", "x@mail.com", "h", "admin").isAdmin()).isFalse();
        assertThat(new User("1", "x", "x@mail.com", "h", null).isAdmin()).isFalse();
    }

    @Test
    void withProfileAndPassword_returnNewInstancesAndKeepIdAndRole() {
        User original = new User("1", "ana", "ana@mail.com", "old", "SOCIO");

        User changed = original.withProfile("ana2", "ana2@mail.com").withPasswordHash("new");

        assertThat(changed).isEqualTo(new User("1", "ana2", "ana2@mail.com", "new", "SOCIO"));
        assertThat(original.getUsername()).isEqualTo("ana");
    }

    @Test
    void hasId_handlesNulls() {
        assertThat(new User("1", "a", "a@a.com", "h", "SOCIO").hasId("1")).isTrue();
        assertThat(new User("1", "a", "a@a.com", "h", "SOCIO").hasId(null)).isFalse();
        assertThat(new User(null, "a", "a@a.com", "h", "SOCIO").hasId(null)).isFalse();
    }

    @Test
    void toString_doesNotExposePasswordHash() {
        assertThat(new User("1", "a", "a@a.com", "secret-hash", "SOCIO").toString()).doesNotContain("secret-hash");
    }
}
