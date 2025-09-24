package com.nelumbo.webflux.service;

import com.nelumbo.webflux.dto.request.MallCenterRequest;
import com.nelumbo.webflux.dto.response.MallCenterResponse;
import com.nelumbo.webflux.dto.response.UserResponse;
import com.nelumbo.webflux.entity.MallCenter;
import com.nelumbo.webflux.exception.exceptions.MallCenterNotFoundException;
import com.nelumbo.webflux.mapper.MallCenterMapper;
import com.nelumbo.webflux.repository.MallCenterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MallCenterServiceTest {

    @Mock
    private MallCenterRepository mallCenterRepository;

    @Mock
    private MallCenterMapper mallCenterMapper;

    @Mock
    private UserService userService;

    @InjectMocks
    private MallCenterService mallCenterService;

    private MallCenter mallCenter;
    private MallCenterResponse mallCenterResponse;
    private MallCenterRequest mallCenterRequest;

    @BeforeEach
    void setUp() {
        mallCenter = new MallCenter("MallTest", "Mall A", 100L, "1");
        mallCenter.setCapacityLocals(100L);

        mallCenterResponse = new MallCenterResponse();
        mallCenterResponse.setId("1");
        mallCenterResponse.setName("Mall A");

        mallCenterRequest = new MallCenterRequest();
        mallCenterRequest.setName("Mall A");
        mallCenterRequest.setAddress("Address A");
        mallCenterRequest.setCapacityLocals("100L");
        mallCenterRequest.setUserId("1");
    }

    @Test
    void testGetAll() {
        when(mallCenterRepository.findAll()).thenReturn(Flux.just(mallCenter));
        when(mallCenterMapper.toResponse(mallCenter)).thenReturn(mallCenterResponse);

        StepVerifier.create(mallCenterService.getAll())
                .expectNext(mallCenterResponse)
                .verifyComplete();
    }

    @Test
    void testGetById() {
        when(mallCenterRepository.findById("1")).thenReturn(Mono.just(mallCenter));
        when(mallCenterMapper.toResponse(mallCenter)).thenReturn(mallCenterResponse);

        StepVerifier.create(mallCenterService.getById("1"))
                .expectNext(mallCenterResponse)
                .verifyComplete();
    }

    @Test
    void testGetById_notFound() {
        when(mallCenterRepository.findById("1")).thenReturn(Mono.empty());

        StepVerifier.create(mallCenterService.getById("1"))
                .expectError(MallCenterNotFoundException.class)
                .verify();
    }

    @Test
    void testCreateMallCenter() {
        UserResponse userResponse = new UserResponse();
        userResponse.setId("1");

        when(userService.getById(anyString())).thenReturn(Mono.just(userResponse));
        when(mallCenterRepository.save(any(MallCenter.class))).thenReturn(Mono.just(mallCenter));
        when(mallCenterMapper.toResponse(mallCenter)).thenReturn(mallCenterResponse);

        StepVerifier.create(mallCenterService.createMallCenter(mallCenterRequest))
                .expectNext(mallCenterResponse)
                .verifyComplete();
    }

    @Test
    void testUpdateMallCenter() {
        UserResponse userResponse = new UserResponse();
        userResponse.setId("1");

        when(mallCenterRepository.findById("1")).thenReturn(Mono.just(mallCenter));
        when(userService.getById(anyString())).thenReturn(Mono.just(userResponse));
        when(mallCenterRepository.save(any(MallCenter.class))).thenReturn(Mono.just(mallCenter));
        when(mallCenterMapper.toResponse(mallCenter)).thenReturn(mallCenterResponse);

        StepVerifier.create(mallCenterService.updateMallCenter("1", mallCenterRequest))
                .expectNext(mallCenterResponse)
                .verifyComplete();
    }

    @Test
    void testUpdateMallCenter_notFound() {
        when(mallCenterRepository.findById("1")).thenReturn(Mono.empty());

        StepVerifier.create(mallCenterService.updateMallCenter("1", mallCenterRequest))
                .expectError(MallCenterNotFoundException.class)
                .verify();
    }

    @Test
    void testDeleteMallCenter() {
        when(mallCenterRepository.findById("1")).thenReturn(Mono.just(mallCenter));
        when(mallCenterRepository.delete(mallCenter)).thenReturn(Mono.empty());

        StepVerifier.create(mallCenterService.deleteMallCenter("1"))
                .verifyComplete();
    }

    @Test
    void testDeleteMallCenter_notFound() {
        when(mallCenterRepository.findById("1")).thenReturn(Mono.empty());

        StepVerifier.create(mallCenterService.deleteMallCenter("1"))
                .expectError(MallCenterNotFoundException.class)
                .verify();
    }
}
