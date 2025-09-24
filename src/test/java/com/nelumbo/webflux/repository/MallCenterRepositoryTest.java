package com.nelumbo.webflux.repository;

import com.nelumbo.webflux.entity.MallCenter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MallCenterRepositoryTest {

    @Mock
    private MallCenterRepository mallCenterRepository;

    private MallCenter mallCenter1;
    private MallCenter mallCenter2;

    @BeforeEach
    void setUp() {
        mallCenter1 = new MallCenter("MallCenterTest", "Mall A", 100L, "user1");
        mallCenter2 = new MallCenter("MallCenterTest", "Mall B", 100L, "user2");
    }

    @Test
    void testFindByName() {
        when(mallCenterRepository.findByName("Mall A")).thenReturn(Mono.just(mallCenter1));

        Mono<MallCenter> result = mallCenterRepository.findByName("Mall A");

        StepVerifier.create(result)
                .expectNext(mallCenter1)
                .verifyComplete();
    }

    @Test
    void testFindByName_notFound() {
        when(mallCenterRepository.findByName("NonExistentMall")).thenReturn(Mono.empty());

        Mono<MallCenter> result = mallCenterRepository.findByName("NonExistentMall");

        StepVerifier.create(result)
                .verifyComplete();
    }

    @Test
    void testFindByAddress() {
        when(mallCenterRepository.findByAddress("Address A")).thenReturn(Mono.just(mallCenter1));

        Mono<MallCenter> result = mallCenterRepository.findByAddress("Address A");

        StepVerifier.create(result)
                .expectNext(mallCenter1)
                .verifyComplete();
    }

    @Test
    void testFindByAddress_notFound() {
        when(mallCenterRepository.findByAddress("NonExistentAddress")).thenReturn(Mono.empty());

        Mono<MallCenter> result = mallCenterRepository.findByAddress("NonExistentAddress");

        StepVerifier.create(result)
                .verifyComplete();
    }

    @Test
    void testFindByUserId() {
        when(mallCenterRepository.findByUserId("user1")).thenReturn(Flux.just(mallCenter1));
        when(mallCenterRepository.findByUserId("user2")).thenReturn(Flux.just(mallCenter2));
        when(mallCenterRepository.findByUserId("user3")).thenReturn(Flux.empty());

        Flux<MallCenter> result1 = mallCenterRepository.findByUserId("user1");
        Flux<MallCenter> result2 = mallCenterRepository.findByUserId("user2");
        Flux<MallCenter> result3 = mallCenterRepository.findByUserId("user3");

        StepVerifier.create(result1)
                .expectNext(mallCenter1)
                .verifyComplete();

        StepVerifier.create(result2)
                .expectNext(mallCenter2)
                .verifyComplete();

        StepVerifier.create(result3)
                .verifyComplete();
    }
}
