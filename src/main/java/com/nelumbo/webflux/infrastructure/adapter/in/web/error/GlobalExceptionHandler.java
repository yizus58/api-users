package com.nelumbo.webflux.infrastructure.adapter.in.web.error;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nelumbo.webflux.domain.exception.DomainException;
import com.nelumbo.webflux.domain.exception.DuplicateEmailException;
import com.nelumbo.webflux.domain.exception.DuplicateUsernameException;
import com.nelumbo.webflux.domain.exception.ForbiddenOperationException;
import com.nelumbo.webflux.domain.exception.InvalidCredentialsException;
import com.nelumbo.webflux.domain.exception.MallCenterNotFoundException;
import com.nelumbo.webflux.domain.exception.SelfDeletionException;
import com.nelumbo.webflux.domain.exception.UserHasMallCentersException;
import com.nelumbo.webflux.domain.exception.UserNotFoundException;
import com.nelumbo.webflux.infrastructure.adapter.in.web.RequestValidationException;
import com.nelumbo.webflux.infrastructure.exception.JwtProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * The single place where exceptions become HTTP responses (handlers and filters only signal errors).
 * <ul>
 *   <li>Business and request errors keep the existing contract: status + the message as plain text.</li>
 *   <li>Framework status errors (unknown route, wrong method...) keep their status, JSON {"message"}.</li>
 *   <li>Anything else is a 500 with a generic JSON message; details only go to the log.</li>
 * </ul>
 */
@Component
@Order(-2)
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    static final String UNEXPECTED_ERROR = "An unexpected error occurred";
    private static final MediaType TEXT_UTF8 = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ObjectMapper objectMapper;

    public GlobalExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }
        String path = exchange.getRequest().getPath().value();

        if (ex instanceof RequestValidationException) {
            log.warn("Invalid request on {}: {}", path, ex.getMessage());
            return writeText(response, HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        if (ex instanceof ServerWebInputException input) {
            log.warn("Unreadable request on {}: {}", path, input.getReason());
            return writeText(response, HttpStatus.BAD_REQUEST, input.getReason());
        }
        if (ex instanceof ForbiddenOperationException) {
            log.warn("403 on {}: {}", path, ex.getMessage());
            // Same body as Spring Security's own denials (JsonAccessDeniedHandler).
            return writeJson(response, HttpStatus.FORBIDDEN, Map.of("error", ex.getMessage()));
        }
        if (ex instanceof DomainException domain) {
            HttpStatus status = statusOf(domain);
            log.warn("{} on {}: {}", status.value(), path, ex.getMessage());
            return writeText(response, status, ex.getMessage());
        }
        if (ex instanceof JwtProcessingException jwt) {
            log.warn("Rejected token on {}: {}", path, jwt.getMessage());
            return writeText(response, jwt.getStatus(), jwt.getMessage());
        }
        if (ex instanceof ResponseStatusException status) {
            String reason = status.getReason() != null ? status.getReason() : reasonPhrase(status.getStatusCode());
            return writeJson(response, status.getStatusCode(), Map.of("message", reason));
        }
        log.error("Unexpected error on {}", path, ex);
        return writeJson(response, HttpStatus.INTERNAL_SERVER_ERROR, Map.of("message", UNEXPECTED_ERROR));
    }

    static HttpStatus statusOf(DomainException ex) {
        if (ex instanceof UserNotFoundException || ex instanceof MallCenterNotFoundException) {
            return HttpStatus.NOT_FOUND;
        }
        if (ex instanceof DuplicateEmailException || ex instanceof DuplicateUsernameException
                || ex instanceof UserHasMallCentersException || ex instanceof SelfDeletionException) {
            return HttpStatus.CONFLICT;
        }
        if (ex instanceof InvalidCredentialsException) {
            return HttpStatus.UNAUTHORIZED;
        }
        return HttpStatus.BAD_REQUEST;
    }

    private static String reasonPhrase(HttpStatusCode code) {
        HttpStatus status = HttpStatus.resolve(code.value());
        return status != null ? status.getReasonPhrase() : String.valueOf(code.value());
    }

    private Mono<Void> writeText(ServerHttpResponse response, HttpStatusCode status, String body) {
        response.setStatusCode(status);
        response.getHeaders().setContentType(TEXT_UTF8);
        byte[] bytes = (body == null ? "" : body).getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    private Mono<Void> writeJson(ServerHttpResponse response, HttpStatusCode status, Map<String, ?> body) {
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
        } catch (JsonProcessingException e) {
            return Mono.error(e);
        }
    }
}
