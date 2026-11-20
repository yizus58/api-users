package com.nelumbo.webflux.application.service;

import com.nelumbo.webflux.application.port.in.MallCenterCommand;
import com.nelumbo.webflux.application.port.out.MallCenterRepositoryPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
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

    @Mock
    private MallCenterRepositoryPort mallCenterRepository;
    @Mock
    private UserRepositoryPort userRepository;

    private MallCenterManagementService service;
    private final User owner = new User("u1", "ana", "ana@mail.com", "h", "SOCIO");
    private final MallCenter mall = new MallCenter("m1", "Mall", "Calle 1", 10L, "u1");

    @BeforeEach
    void setUp() {
        service = new MallCenterManagementService(mallCenterRepository, userRepository);
    }

    @Test
    void findAll_returnsAll() {
        when(mallCenterRepository.findAll()).thenReturn(Flux.just(mall));

        StepVerifier.create(service.findAll()).expectNext(mall).verifyComplete();
    }

    @Test
    void findById_unknown_failsWithNotFound() {
        when(mallCenterRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.findById("x")).expectError(MallCenterNotFoundException.class).verify();
    }

    @Test
    void create_withExistingOwner_inserts() {
        when(userRepository.findById("u1")).thenReturn(Mono.just(owner));
        when(mallCenterRepository.insert(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.create(new MallCenterCommand("Mall", "Calle 1", 10L, "u1")))
                .assertNext(created -> {
                    assertThat(created.id()).isNotBlank();
                    assertThat(created.name()).isEqualTo("Mall");
                    assertThat(created.capacityLocals()).isEqualTo(10L);
                    assertThat(created.userId()).isEqualTo("u1");
                })
                .verifyComplete();
    }

    @Test
    void create_withUnknownOwner_failsWithUserNotFound() {
        when(userRepository.findById("nope")).thenReturn(Mono.empty());

        StepVerifier.create(service.create(new MallCenterCommand("Mall", "Calle 1", 10L, "nope")))
                .expectError(UserNotFoundException.class)
                .verify();
        verify(mallCenterRepository, never()).insert(any());
    }

    @Test
    void update_existing_keepsIdAndSaves() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));
        when(userRepository.findById("u1")).thenReturn(Mono.just(owner));
        when(mallCenterRepository.update(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.update("m1", new MallCenterCommand("Mall 2", "Calle 2", 20L, "u1")))
                .expectNext(new MallCenter("m1", "Mall 2", "Calle 2", 20L, "u1"))
                .verifyComplete();
    }

    @Test
    void update_unknownMall_failsBeforeCheckingOwner() {
        when(mallCenterRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.update("x", new MallCenterCommand("Mall", "Calle", 1L, "u1")))
                .expectError(MallCenterNotFoundException.class)
                .verify();
        verify(userRepository, never()).findById(anyString());
    }

    @Test
    void update_unknownOwner_failsWithUserNotFound() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));
        when(userRepository.findById("nope")).thenReturn(Mono.empty());

        StepVerifier.create(service.update("m1", new MallCenterCommand("Mall", "Calle", 1L, "nope")))
                .expectError(UserNotFoundException.class)
                .verify();
        verify(mallCenterRepository, never()).update(any());
    }

    @Test
    void delete_existing_deletes() {
        when(mallCenterRepository.findById("m1")).thenReturn(Mono.just(mall));
        when(mallCenterRepository.deleteById("m1")).thenReturn(Mono.empty());

        StepVerifier.create(service.delete("m1")).verifyComplete();
        verify(mallCenterRepository).deleteById("m1");
    }

    @Test
    void delete_unknown_failsWithNotFound() {
        when(mallCenterRepository.findById("x")).thenReturn(Mono.empty());

        StepVerifier.create(service.delete("x")).expectError(MallCenterNotFoundException.class).verify();
    }
}
