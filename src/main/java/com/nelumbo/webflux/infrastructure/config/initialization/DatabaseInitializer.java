package com.nelumbo.webflux.infrastructure.config.initialization;

import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.domain.model.User;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Seeds the administrator (admin@mail.com, role ADMIN) on startup if it does not exist. */
@Component
@DependsOnDatabaseInitialization
public class DatabaseInitializer {

    static final String ADMIN_EMAIL = "admin@mail.com";
    static final String ADMIN_USERNAME = "admin";
    private static final Logger logger = LoggerFactory.getLogger(DatabaseInitializer.class);

    private final UserRepositoryPort userRepository;
    private final PasswordHasherPort passwordHasher;
    private final String adminPassword;

    public DatabaseInitializer(UserRepositoryPort userRepository, PasswordHasherPort passwordHasher,
                               @Value("${admin.password}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.adminPassword = adminPassword;
    }

    @PostConstruct
    public void initialize() {
        userRepository.findByEmail(ADMIN_EMAIL)
                .hasElement()
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        logger.info("Admin user already exists.");
                        return Mono.empty();
                    }
                    logger.info("Creating admin user...");
                    return passwordHasher.hash(adminPassword)
                            .map(hash -> User.newAdmin(ADMIN_USERNAME, ADMIN_EMAIL, hash))
                            .flatMap(userRepository::insert)
                            .doOnSuccess(u -> logger.info("Admin user created successfully."));
                })
                .block();
    }
}
