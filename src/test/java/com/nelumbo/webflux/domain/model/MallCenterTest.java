package com.nelumbo.webflux.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MallCenterTest {

    @Test
    void create_generatesId() {
        MallCenter mall = MallCenter.create("Mall", "Calle 1", 10L, "u1");

        assertThat(mall.id()).isNotBlank();
        assertThat(mall.capacityLocals()).isEqualTo(10L);
    }

    @Test
    void update_keepsId() {
        MallCenter mall = new MallCenter("m1", "Mall", "Calle 1", 10L, "u1");

        assertThat(mall.update("Mall 2", "Calle 2", 20L, "u2"))
                .isEqualTo(new MallCenter("m1", "Mall 2", "Calle 2", 20L, "u2"));
    }

    @Test
    void isOwnedBy_comparesTheOwnerId() {
        MallCenter mall = new MallCenter("m1", "Mall", "Calle 1", 10L, "u1");

        assertThat(mall.isOwnedBy("u1")).isTrue();
        assertThat(mall.isOwnedBy("u2")).isFalse();
        assertThat(mall.isOwnedBy(null)).isFalse();
    }
}
