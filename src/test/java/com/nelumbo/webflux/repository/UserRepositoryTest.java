package com.nelumbo.webflux.repository;

import com.nelumbo.webflux.entity.User;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import reactor.test.StepVerifier;

@DataR2dbcTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User user;

    @BeforeAll
    void setUp() {
        userRepository.findByUsername("testuser")
                .flatMap(userRepository::delete)
                .block();

        user = new User("testuser", "password", "test@example.com", "SOCIO");
        userRepository.save(user).block();
    }

    @AfterAll
    void tearDown() {
        userRepository.delete(user).block();
    }

    @Test
    @Order(1)
    void findByEmailFound() {
        StepVerifier.create(userRepository.findByEmail("test@example.com"))
                .expectNextMatches(userDb -> userDb.getEmail().equals("test@example.com"))
                .verifyComplete();
    }

    @Test
    @Order(2)
    void findByEmailNotFound() {
        StepVerifier.create(userRepository.findByEmail("wrong@example.com"))
                .verifyComplete();
    }

    @Test
    @Order(3)
    void findByUsernameFound() {
        StepVerifier.create(userRepository.findByUsername("testuser"))
                .expectNextMatches(userDb -> userDb.getUsername().equals("testuser"))
                .verifyComplete();
    }

    @Test
    @Order(4)
    void findByUsernameNotFound() {
        StepVerifier.create(userRepository.findByUsername("wronguser"))
                .verifyComplete();
    }
}
