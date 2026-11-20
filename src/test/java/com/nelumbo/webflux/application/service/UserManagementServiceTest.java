package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.Actor;
import com.nelumbo.webflux.application.port.in.CreateUserCommand;
import com.nelumbo.webflux.application.port.in.UpdateUserCommand;
import com.nelumbo.webflux.application.port.out.MallCenterRepositoryPort;
import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.exception.DuplicateEmailException;
import com.nelumbo.webflux.domain.exception.DuplicateUsernameException;
import com.nelumbo.webflux.domain.exception.SelfDeletionException;
import com.nelumbo.webflux.domain.exception.UserHasMallCentersException;
import com.nelumbo.webflux.domain.exception.UserNotFoundException;
import com.nelumbo.webflux.domain.model.MallCenter;
import com.nelumbo.webflux.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserManagementServiceTest {

    @Mock
    private UserRepositoryPort userRepository;
    @Mock
    private MallCenterRepositoryPort mallCenterRepository;
    @Mock
    private PasswordHasherPort passwordHasher;

    private UserManagementService service;
    private final User ana = new User("u1", "ana", "ana@mail.com", "old-hash", "SOCIO");

    @BeforeEach
    void setUp() {
        service = new UserManagementService(userRepository, mallCenterRepository, passwordHasher);
    }

    @Test
    void findAll_returnsAllUsers() {
        when(userRepository.findAll()).thenReturn(Flux.just(ana));

        StepVerifier.create(service.findAll()).expectNext(ana).verifyComplete();
    }

    @Test
    void findById_includesMallCenters() {
        MallCenter mall = new MallCenter("m1", "Mall", "Calle", 3L, "u1");
        when(userRepository.findById("u1")).thenReturn(Mono.just(ana));
        when(mallCenterRepository.findByUserId("u1")).thenReturn(Flux.just(mall));

        StepVerifier.create(service.findById("u1"))
                .expectNextMatches(details -> details.user().equals(ana) && details.mallCenters().equals(List.of(mall)))
                .verifyComplete();
    }

    @Test
    void findById_unknown_failsWithNotFound() {
        when(userRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.findById("x")).expectError(UserNotFoundException.class).verify();
    }

    @Test
    void create_hashesPasswordAndInsertsPartner() {
        when(userRepository.findByEmail("new@mail.com")).thenReturn(Mono.empty());
        when(userRepository.findByUsername("new")).thenReturn(Mono.empty());
        when(passwordHasher.hash("secret123")).thenReturn(Mono.just("hashed"));
        when(userRepository.insert(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.create(new CreateUserCommand("new", "new@mail.com", "secret123")))
                .assertNext(user -> {
                    assertThat(user.getUsername()).isEqualTo("new");
                    assertThat(user.getEmail()).isEqualTo("new@mail.com");
                    assertThat(user.getPasswordHash()).isEqualTo("hashed");
                    assertThat(user.getRole()).isEqualTo("SOCIO");
                    assertThat(user.getId()).isNotBlank();
                })
                .verifyComplete();
    }

    @Test
    void create_withTakenEmail_failsBeforeCheckingUsername() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Mono.just(ana));

        StepVerifier.create(service.create(new CreateUserCommand("other", "ana@mail.com", "secret123")))
                .expectErrorSatisfies(e -> assertThat(e)
                        .isInstanceOf(DuplicateEmailException.class)
                        .hasMessage("El email ana@mail.com ya está registrado"))
                .verify();
        verify(userRepository, never()).findByUsername(anyString());
        verify(userRepository, never()).insert(any());
    }

    @Test
    void create_withTakenUsername_fails() {
        when(userRepository.findByEmail("other@mail.com")).thenReturn(Mono.empty());
        when(userRepository.findByUsername("ana")).thenReturn(Mono.just(ana));

        StepVerifier.create(service.create(new CreateUserCommand("ana", "other@mail.com", "secret123")))
                .expectErrorSatisfies(e -> assertThat(e)
                        .isInstanceOf(DuplicateUsernameException.class)
                        .hasMessage("El nombre de usuario ana ya está registrado"))
                .verify();
        verify(passwordHasher, never()).hash(anyString());
    }

    @Test
    void update_changesProfileAndRehashesPassword() {
        when(userRepository.findById("u1")).thenReturn(Mono.just(ana));
        when(userRepository.findByEmail("ana2@mail.com")).thenReturn(Mono.empty());
        when(userRepository.findByUsername("ana2")).thenReturn(Mono.empty());
        when(passwordHasher.hash("newpass1")).thenReturn(Mono.just("new-hash"));
        when(userRepository.update(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.update("u1", new UpdateUserCommand("ana2", "ana2@mail.com", "newpass1")))
                .expectNext(new User("u1", "ana2", "ana2@mail.com", "new-hash", "SOCIO"))
                .verifyComplete();
    }

    @Test
    void update_withoutPassword_keepsHash_andAllowsOwnEmailAndUsername() {
        when(userRepository.findById("u1")).thenReturn(Mono.just(ana));
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Mono.just(ana));
        when(userRepository.findByUsername("ana")).thenReturn(Mono.just(ana));
        when(userRepository.update(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.update("u1", new UpdateUserCommand("ana", "ana@mail.com", "")))
                .expectNext(ana)
                .verifyComplete();
        verify(passwordHasher, never()).hash(anyString());
    }

    @Test
    void update_withEmailOfAnotherUser_fails() {
        User bob = new User("u2", "bob", "bob@mail.com", "h", "SOCIO");
        when(userRepository.findById("u1")).thenReturn(Mono.just(ana));
        when(userRepository.findByEmail("bob@mail.com")).thenReturn(Mono.just(bob));

        StepVerifier.create(service.update("u1", new UpdateUserCommand("ana", "bob@mail.com", null)))
                .expectError(DuplicateEmailException.class)
                .verify();
        verify(userRepository, never()).update(any());
    }

    @Test
    void update_withUsernameOfAnotherUser_fails() {
        User bob = new User("u2", "bob", "bob@mail.com", "h", "SOCIO");
        when(userRepository.findById("u1")).thenReturn(Mono.just(ana));
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Mono.just(ana));
        when(userRepository.findByUsername("bob")).thenReturn(Mono.just(bob));

        StepVerifier.create(service.update("u1", new UpdateUserCommand("bob", "ana@mail.com", null)))
                .expectError(DuplicateUsernameException.class)
                .verify();
    }

    @Test
    void update_unknownUser_failsWithNotFound() {
        when(userRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.update("x", new UpdateUserCommand("a", "a@mail.com", null)))
                .expectError(UserNotFoundException.class)
                .verify();
    }

    private static final Actor ADMIN = new Actor("admin-id", "ADMIN");

    @Test
    void delete_userWithoutMallCenters_deletesById() {
        when(userRepository.findById("u1")).thenReturn(Mono.just(ana));
        when(mallCenterRepository.findByUserId("u1")).thenReturn(Flux.empty());
        when(userRepository.deleteById("u1")).thenReturn(Mono.empty());

        StepVerifier.create(service.delete(ADMIN, "u1")).verifyComplete();
        ArgumentCaptor<String> id = ArgumentCaptor.forClass(String.class);
        verify(userRepository).deleteById(id.capture());
        assertThat(id.getValue()).isEqualTo("u1");
    }

    @Test
    void delete_userWithMallCenters_failsWithConflictAndDeletesNothing() {
        when(userRepository.findById("u1")).thenReturn(Mono.just(ana));
        when(mallCenterRepository.findByUserId("u1"))
                .thenReturn(Flux.just(new MallCenter("m1", "Mall", "Calle 1", 10L, "u1")));

        StepVerifier.create(service.delete(ADMIN, "u1")).expectError(UserHasMallCentersException.class).verify();
        verify(userRepository, never()).deleteById(anyString());
    }

    @Test
    void delete_foreignKeyRaceReportedByTheRepository_isTheSameConflict() {
        when(userRepository.findById("u1")).thenReturn(Mono.just(ana));
        when(mallCenterRepository.findByUserId("u1")).thenReturn(Flux.empty());
        when(userRepository.deleteById("u1")).thenReturn(Mono.error(new UserHasMallCentersException()));

        StepVerifier.create(service.delete(ADMIN, "u1")).expectError(UserHasMallCentersException.class).verify();
    }

    @Test
    void delete_ownAccount_isRefused() {
        StepVerifier.create(service.delete(ADMIN, "admin-id")).expectError(SelfDeletionException.class).verify();
        verify(userRepository, never()).findById(anyString());
        verify(userRepository, never()).deleteById(anyString());
    }

    @Test
    void delete_unknownUser_failsWithNotFound() {
        when(userRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.delete(ADMIN, "x")).expectError(UserNotFoundException.class).verify();
        verify(userRepository, never()).deleteById(anyString());
    }
}
