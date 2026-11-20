package com.nelumbo.webflux.infrastructure.adapter.out.security;

import com.nelumbo.webflux.infrastructure.adapter.out.security.JwtService;
import com.nelumbo.webflux.domain.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecurityAdaptersTest {

    private static final String SIGNING_KEY = "test-only-signing-key-not-used-outside-tests-0123456789";

    private final BCryptPasswordHasherAdapter hasher = new BCryptPasswordHasherAdapter(new BCryptPasswordEncoder());

    @Test
    void hashThenVerify() {
        String hash = hasher.hash("secret123").block();

        assertThat(hash).isNotEqualTo("secret123").startsWith("$2");
        StepVerifier.create(hasher.verify("secret123", hash)).expectNext(true).verifyComplete();
        StepVerifier.create(hasher.verify("wrong", hash)).expectNext(false).verifyComplete();
    }

    @Test
    void verify_withoutStoredHash_stillChecksAgainstADummyHashAndReturnsFalse() {
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode(anyString())).thenReturn("dummy-hash");
        BCryptPasswordHasherAdapter adapter = new BCryptPasswordHasherAdapter(encoder);

        StepVerifier.create(adapter.verify("secret123", null)).expectNext(false).verifyComplete();
        verify(encoder, times(1)).matches("secret123", "dummy-hash");
    }

    @Test
    void hashing_runsOffTheCallingThread() {
        AtomicReference<String> thread = new AtomicReference<>();
        Mono.just("x").flatMap(v -> hasher.hash("secret123"))
                .doOnNext(v -> thread.set(Thread.currentThread().getName()))
                .block();

        assertThat(thread.get()).contains("boundedElastic");
    }

    @Test
    void issuedToken_carriesSubjectAndClaims() {
        JwtService jwtService = new JwtService(SIGNING_KEY, 6);
        JwtTokenProviderAdapter tokens = new JwtTokenProviderAdapter(jwtService);
        User admin = new User("u1", "admin", "admin@mail.com", "h", "ADMIN");

        String token = tokens.issueAccessToken(admin);

        assertThat(jwtService.extractUsername(token)).isEqualTo("admin");
        assertThat(jwtService.extractUid(token)).isEqualTo("u1");
        assertThat(jwtService.extractRole(token)).isEqualTo("ADMIN");
        assertThat((String) jwtService.extractClaim(token, c -> c.get("email", String.class))).isEqualTo("admin@mail.com");
    }
}
