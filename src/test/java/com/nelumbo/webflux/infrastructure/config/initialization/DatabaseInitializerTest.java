package com.nelumbo.webflux.infrastructure.config.initialization;

import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.model.User;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DatabaseInitializerTest {

    private final UserRepositoryPort users = mock(UserRepositoryPort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);

    @Test
    void seedsTheAdminWhenMissing() {
        when(users.findByEmail("admin@mail.com")).thenReturn(Mono.empty());
        when(hasher.hash("pw")).thenReturn(Mono.just("hashed"));
        when(users.insert(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        new DatabaseInitializer(users, hasher, "pw").initialize();

        ArgumentCaptor<User> admin = ArgumentCaptor.forClass(User.class);
        verify(users).insert(admin.capture());
        assertThat(admin.getValue().isAdmin()).isTrue();
        assertThat(admin.getValue().getUsername()).isEqualTo("admin");
        assertThat(admin.getValue().getPasswordHash()).isEqualTo("hashed");
    }

    @Test
    void doesNothingWhenTheAdminExists() {
        when(users.findByEmail("admin@mail.com")).thenReturn(Mono.just(User.newAdmin("admin", "admin@mail.com", "h")));

        new DatabaseInitializer(users, hasher, "pw").initialize();

        verify(users, never()).insert(any());
        verify(hasher, never()).hash(anyString());
    }
}
