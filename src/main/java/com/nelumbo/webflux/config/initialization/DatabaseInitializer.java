package com.nelumbo.webflux.config.initialization;

import com.nelumbo.webflux.entity.User;
import com.nelumbo.webflux.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@DependsOn("databaseCreationInitializer")
public class DatabaseInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseInitializer.class);

    @Value("${admin.password}")
    private String passwordAdmin;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    public void initialize() {
        initializeAdminUser();
    }

    private void initializeAdminUser() {
        userRepository.findByEmail("admin@mail.com")
                .hasElement()
                .flatMap(exists -> {
                    if (Boolean.FALSE.equals(exists)) {
                        logger.info("Creating admin user...");
                        User admin = new User(
                                "admin",
                                passwordEncoder.encode(passwordAdmin),
                                "admin@mail.com",
                                "ADMIN",
                                null
                        );
                        return userRepository.save(admin)
                                .doOnSuccess(u -> logger.info("Admin user created successfully."));
                    } else {
                        logger.info("Admin user already exists.");
                        return Mono.empty();
                    }
                })
                .block();
    }
}
