package com.nelumbo.webflux.exception;

import com.nelumbo.webflux.exception.exceptions.DuplicateEmailException;
import com.nelumbo.webflux.exception.exceptions.DuplicateUsernameException;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Order(-2)
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        Map<String, Object> response = new HashMap<>();
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;

        if (ex instanceof WebExchangeBindException) {
            status = HttpStatus.BAD_REQUEST;
            response.put("message", "Validation failed");
            List<Map<String, Object>> errors = ((WebExchangeBindException) ex).getBindingResult()
                    .getFieldErrors()
                    .stream()
                    .map(error -> {
                        Map<String, Object> errorMap = new HashMap<>();
                        errorMap.put("message", error.getDefaultMessage());
                        errorMap.put("Request", error.getObjectName());
                        errorMap.put("field", error.getField());
                        errorMap.put("rejectedValue", error.getRejectedValue());
                        errorMap.put("bindingFailure", error.isBindingFailure());
                        errorMap.put("code", error.getCode());
                        return errorMap;
                    })
                    .collect(Collectors.toList());
            response.put("errors", errors);
        } else if (ex instanceof DuplicateEmailException || ex instanceof DuplicateUsernameException ) {
            status = HttpStatus.CONFLICT;
            response.put("message", ex.getMessage());
        } else {
            response.put("message", "An unexpected error occurred");
            response.put("error", ex.getClass().getName());
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");

        try {
            byte[] bytes = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsBytes(response);
            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
        } catch (Exception e) {
            return Mono.error(e);
        }
    }
}
