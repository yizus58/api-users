package com.nelumbo.webflux.application.port.in;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ActorTest {

    @Test
    void isAdmin_onlyForTheAdminRole() {
        assertThat(new Actor("a", "ADMIN").isAdmin()).isTrue();
        assertThat(new Actor("s", "SOCIO").isAdmin()).isFalse();
        assertThat(new Actor("x", null).isAdmin()).isFalse();
    }

    @Test
    void is_matchesTheOwnIdOnly() {
        Actor actor = new Actor("s", "SOCIO");

        assertThat(actor.is("s")).isTrue();
        assertThat(actor.is("other")).isFalse();
        assertThat(actor.is(null)).isFalse();
        assertThat(new Actor(null, "SOCIO").is(null)).isFalse();
    }
}
