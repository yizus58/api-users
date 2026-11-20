package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.Actor;
import com.nelumbo.webflux.application.port.in.MallCenterCommand;
import com.nelumbo.webflux.application.port.out.MallCenterRepositoryPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.exception.ForbiddenOperationException;
import com.nelumbo.webflux.domain.exception.MallCenterNotFoundException;
import com.nelumbo.webflux.domain.exception.UserNotFoundException;
import com.nelumbo.webflux.domain.model.MallCenter;
import com.nelumbo.webflux.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MallCenterManagementServiceTest {

    private static final Actor ADMIN = new Actor("admin-id", "ADMIN");
    private static final Actor OWNER = new Actor("u1", "SOCIO");
    private static final Actor OTHER = new Actor("u2", "SOCIO");

    @Mock
    private MallCenterRepositoryPort mallCenterRepository;
    @Mock
    private UserRepositoryPort userRepository;

    private MallCenterManagementService service;
    private final User owner = new User("u1", "ana", "ana@mail.com", "h", "SOCIO");
    private final User other = new User("u2", "bob", "bob@mail.com", "h", "SOCIO");
    private final MallCenter mall = new MallCenter("m1", "Mall", "Calle 1", 10L, "u1");

    @BeforeEach
    void setUp() {
        service = new MallCenterManagementService(mallCenterRepository, userRepository);
    }

    // findAll

    @Test
    void findAll_admin_seesEveryMallCenter() {
        when(mallCenterRepository.findAll()).thenReturn(Flux.just(mall));

        StepVerifier.create(service.findAll(ADMIN)).expectNext(mall).verifyComplete();
        verify(mallCenterRepository, never()).findByUserId(anyString());
    }

    @Test
    void findAll_partner_seesOnlyItsOwn() {
        when(mallCenterRepository.findByUserId("u1")).thenReturn(Flux.just(mall));

        StepVerifier.create(service.findAll(OWNER)).expectNext(mall).verifyComplete();
        verify(mallCenterRepository, never()).findAll();
    }

    // findById

    @Test
    void findById_ownerAndAdmin_getIt() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));

        StepVerifier.create(service.findById(OWNER, "m1")).expectNext(mall).verifyComplete();
        StepVerifier.create(service.findById(ADMIN, "m1")).expectNext(mall).verifyComplete();
    }

    @Test
    void findById_otherPartner_isForbidden() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));

        StepVerifier.create(service.findById(OTHER, "m1")).expectError(ForbiddenOperationException.class).verify();
    }

    @Test
    void findById_unknown_failsWithNotFound() {
        when(mallCenterRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.findById(ADMIN, "x")).expectError(MallCenterNotFoundException.class).verify();
    }

    // create

    @Test
    void create_partnerForItself_inserts() {
        when(userRepository.findById("u1")).thenReturn(Mono.just(owner));
        when(mallCenterRepository.insert(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.create(OWNER, new MallCenterCommand("Mall", "Calle 1", 10L, "u1")))
                .assertNext(created -> {
                    assertThat(created.id()).isNotBlank();
                    assertThat(created.name()).isEqualTo("Mall");
                    assertThat(created.capacityLocals()).isEqualTo(10L);
                    assertThat(created.userId()).isEqualTo("u1");
                })
                .verifyComplete();
    }

    @Test
    void create_adminForAnyUser_inserts() {
        when(userRepository.findById("u2")).thenReturn(Mono.just(other));
        when(mallCenterRepository.insert(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.create(ADMIN, new MallCenterCommand("Mall", "Calle 1", 10L, "u2")))
                .assertNext(created -> assertThat(created.userId()).isEqualTo("u2"))
                .verifyComplete();
    }

    @Test
    void create_partnerForSomebodyElse_isForbidden() {
        StepVerifier.create(service.create(OWNER, new MallCenterCommand("Mall", "Calle 1", 10L, "u2")))
                .expectError(ForbiddenOperationException.class)
                .verify();
        verify(userRepository, never()).findById(anyString());
        verify(mallCenterRepository, never()).insert(any());
    }

    @Test
    void create_withUnknownOwner_failsWithUserNotFound() {
        when(userRepository.findById("nope")).thenReturn(Mono.empty());

        StepVerifier.create(service.create(ADMIN, new MallCenterCommand("Mall", "Calle 1", 10L, "nope")))
                .expectError(UserNotFoundException.class)
                .verify();
        verify(mallCenterRepository, never()).insert(any());
    }

    // update

    @Test
    void update_byOwner_keepsIdAndSaves() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));
        when(userRepository.findById("u1")).thenReturn(Mono.just(owner));
        when(mallCenterRepository.update(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.update(OWNER, "m1", new MallCenterCommand("Mall 2", "Calle 2", 20L, "u1")))
                .expectNext(new MallCenter("m1", "Mall 2", "Calle 2", 20L, "u1"))
                .verifyComplete();
    }

    @Test
    void update_adminMayReassignToAnotherUser() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));
        when(userRepository.findById("u2")).thenReturn(Mono.just(other));
        when(mallCenterRepository.update(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.update(ADMIN, "m1", new MallCenterCommand("Mall", "Calle 1", 10L, "u2")))
                .expectNext(new MallCenter("m1", "Mall", "Calle 1", 10L, "u2"))
                .verifyComplete();
    }

    @Test
    void update_otherPartnersMallCenter_isForbidden() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));

        StepVerifier.create(service.update(OTHER, "m1", new MallCenterCommand("Mall", "Calle", 1L, "u2")))
                .expectError(ForbiddenOperationException.class)
                .verify();
        verify(mallCenterRepository, never()).update(any());
    }

    @Test
    void update_ownerCannotHandItOverToSomebodyElse() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));

        StepVerifier.create(service.update(OWNER, "m1", new MallCenterCommand("Mall", "Calle", 1L, "u2")))
                .expectError(ForbiddenOperationException.class)
                .verify();
        verify(mallCenterRepository, never()).update(any());
    }

    @Test
    void update_unknownMall_failsBeforeCheckingOwner() {
        when(mallCenterRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.update(ADMIN, "x", new MallCenterCommand("Mall", "Calle", 1L, "u1")))
                .expectError(MallCenterNotFoundException.class)
                .verify();
        verify(userRepository, never()).findById(anyString());
    }

    @Test
    void update_unknownOwner_failsWithUserNotFound() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));
        when(userRepository.findById("nope")).thenReturn(Mono.empty());

        StepVerifier.create(service.update(ADMIN, "m1", new MallCenterCommand("Mall", "Calle", 1L, "nope")))
                .expectError(UserNotFoundException.class)
                .verify();
        verify(mallCenterRepository, never()).update(any());
    }

    // delete

    @Test
    void delete_byOwnerOrAdmin_deletes() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));
        when(mallCenterRepository.deleteById("m1")).thenReturn(Mono.empty());

        StepVerifier.create(service.delete(OWNER, "m1")).verifyComplete();
        StepVerifier.create(service.delete(ADMIN, "m1")).verifyComplete();
    }

    @Test
    void delete_otherPartner_isForbidden() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));

        StepVerifier.create(service.delete(OTHER, "m1")).expectError(ForbiddenOperationException.class).verify();
        verify(mallCenterRepository, never()).deleteById(anyString());
    }

    @Test
    void delete_unknown_failsWithNotFound() {
        when(mallCenterRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.delete(ADMIN, "x")).expectError(MallCenterNotFoundException.class).verify();
    }
}
