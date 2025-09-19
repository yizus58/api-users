package com.nelumbo.webflux.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nelumbo.webflux.constant.ErrorConstants;
import com.nelumbo.webflux.exception.exceptions.DuplicateEmailException;
import com.nelumbo.webflux.exception.exceptions.DuplicateUsernameException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Order(-2)
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        Map<String, Object> response = new HashMap<>();
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;

        if (ex instanceof WebExchangeBindException webExchangeBindException) {
            status = HttpStatus.BAD_REQUEST;
            response.put(ErrorConstants.MESSAGE, ErrorConstants.VALIDATION_FAILED);
            List<Map<String, Object>> errors = webExchangeBindException.getBindingResult()
                    .getFieldErrors()
                    .stream()
                    .map(error -> {
                        Map<String, Object> errorMap = new HashMap<>();
                        errorMap.put(ErrorConstants.MESSAGE, error.getDefaultMessage());
                        errorMap.put(ErrorConstants.REQUEST, error.getObjectName());
                        errorMap.put(ErrorConstants.FIELD, error.getField());
                        errorMap.put(ErrorConstants.REJECTED_VALUE, error.getRejectedValue());
                        errorMap.put(ErrorConstants.BINDING_FAILURE, error.isBindingFailure());
                        errorMap.put(ErrorConstants.CODE, error.getCode());
                        return errorMap;
                    })
                    .toList();
            response.put(ErrorConstants.ERRORS, errors);
        } else if (ex instanceof DuplicateEmailException || ex instanceof DuplicateUsernameException) {
            status = HttpStatus.CONFLICT;
            response.put(ErrorConstants.MESSAGE, ex.getMessage());
        } else {
            response.put(ErrorConstants.MESSAGE, ErrorConstants.UNEXPECTED_ERROR);
            response.put(ErrorConstants.ERROR, ex.getClass().getName());
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Mono<DataBuffer> buffer = Mono.fromCallable(() -> objectMapper.writeValueAsBytes(response))
                .map(bytes -> exchange.getResponse().bufferFactory().wrap(bytes));

        return exchange.getResponse().writeWith(buffer)
                .doOnError(error -> log.error("Error writing error response", error));
    }
}
