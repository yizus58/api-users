
package com.nelumbo.webflux.handler;

import com.nelumbo.webflux.dto.request.MallCenterRequest;
import com.nelumbo.webflux.dto.response.MallCenterResponse;
import com.nelumbo.webflux.exception.exceptions.InvalidCredentialsException;
import com.nelumbo.webflux.exception.exceptions.MallCenterNotFoundException;
import com.nelumbo.webflux.service.MallCenterService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Collections;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class MallCenterHandlerTest {

    @Mock
    private MallCenterService mallCenterService;

    @Mock
    private Validator validator;

    @Mock
    private ServerRequest serverRequest;

    @InjectMocks
    private MallCenterHandler mallCenterHandler;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetAllMallCenters() {
        when(mallCenterService.getAll()).thenReturn(Flux.just(new MallCenterResponse()));
        Mono<ServerResponse> response = mallCenterHandler.getAllMallCenters();
        StepVerifier.create(response)
                .expectNextMatches(res -> res.statusCode().equals(HttpStatus.OK))
                .verifyComplete();
    }

    @Test
    void testGetIdMallCenters() {
        when(serverRequest.pathVariable("id")).thenReturn("1");
        when(mallCenterService.getById("1")).thenReturn(Mono.just(new MallCenterResponse()));
        Mono<ServerResponse> response = mallCenterHandler.getIdMallCenters(serverRequest);
        StepVerifier.create(response)
                .expectNextMatches(res -> res.statusCode().equals(HttpStatus.OK))
                .verifyComplete();
    }

    @Test
    void testGetIdMallCenters_notFound() {
        when(serverRequest.pathVariable("id")).thenReturn("1");
        when(mallCenterService.getById("1")).thenReturn(Mono.error(new MallCenterNotFoundException("Mall not found")));
        Mono<ServerResponse> response = mallCenterHandler.getIdMallCenters(serverRequest);
        StepVerifier.create(response)
                .expectNextMatches(res -> res.statusCode().equals(HttpStatus.NOT_FOUND))
                .verifyComplete();
    }

    @Test
    void testCreateMallCenter() {
        MallCenterRequest mallCenterRequest = new MallCenterRequest();
        when(serverRequest.bodyToMono(MallCenterRequest.class)).thenReturn(Mono.just(mallCenterRequest));
        when(validator.validate(any(MallCenterRequest.class))).thenReturn(Collections.emptySet());
        when(mallCenterService.createMallCenter(any(MallCenterRequest.class))).thenReturn(Mono.just(new MallCenterResponse()));

        Mono<ServerResponse> response = mallCenterHandler.createMallCenter(serverRequest);

        StepVerifier.create(response)
                .expectNextMatches(res -> res.statusCode().equals(HttpStatus.CREATED))
                .verifyComplete();
    }

    @Test
    void testCreateMallCenter_validationError() {
        MallCenterRequest mallCenterRequest = new MallCenterRequest();
        Set<ConstraintViolation<MallCenterRequest>> violations = Set.of(new ConstraintViolation<>() {
            @Override
            public String getMessage() {
                return "error";
            }

            @Override
            public String getMessageTemplate() {
                return null;
            }

            @Override
            public MallCenterRequest getRootBean() {
                return null;
            }

            @Override
            public Class<MallCenterRequest> getRootBeanClass() {
                return null;
            }

            @Override
            public Object getLeafBean() {
                return null;
            }

            @Override
            public Object[] getExecutableParameters() {
                return new Object[0];
            }

            @Override
            public Object getExecutableReturnValue() {
                return null;
            }

            @Override
            public jakarta.validation.Path getPropertyPath() {
                return null;
            }



            @Override
            public Object getInvalidValue() {
                return null;
            }

            @Override
            public jakarta.validation.metadata.ConstraintDescriptor<?> getConstraintDescriptor() {
                return null;
            }

            @Override
            public <U> U unwrap(Class<U> type) {
                return null;
            }
        });
        when(serverRequest.bodyToMono(MallCenterRequest.class)).thenReturn(Mono.just(mallCenterRequest));
        when(validator.validate(any(MallCenterRequest.class))).thenReturn(violations);

        Mono<ServerResponse> response = mallCenterHandler.createMallCenter(serverRequest);

        StepVerifier.create(response)
                .expectNextMatches(res -> res.statusCode().equals(HttpStatus.BAD_REQUEST))
                .verifyComplete();
    }

    @Test
    void testUpdateMallCenter() {
        when(serverRequest.pathVariable("id")).thenReturn("1");
        MallCenterRequest mallCenterRequest = new MallCenterRequest();
        when(serverRequest.bodyToMono(MallCenterRequest.class)).thenReturn(Mono.just(mallCenterRequest));
        when(validator.validate(any(MallCenterRequest.class))).thenReturn(Collections.emptySet());
        when(mallCenterService.updateMallCenter(any(String.class), any(MallCenterRequest.class))).thenReturn(Mono.just(new MallCenterResponse()));

        Mono<ServerResponse> response = mallCenterHandler.updateMallCenter(serverRequest);

        StepVerifier.create(response)
                .expectNextMatches(res -> res.statusCode().equals(HttpStatus.OK))
                .verifyComplete();
    }

    @Test
    void testDeleteMallCenter() {
        when(serverRequest.pathVariable("id")).thenReturn("1");
        when(mallCenterService.deleteMallCenter("1")).thenReturn(Mono.empty());
        Mono<ServerResponse> response = mallCenterHandler.deleteMallCenter(serverRequest);
        StepVerifier.create(response)
                .expectNextMatches(res -> res.statusCode().equals(HttpStatus.NO_CONTENT))
                .verifyComplete();
    }
}
