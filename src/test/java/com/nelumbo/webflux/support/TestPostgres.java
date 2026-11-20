package com.nelumbo.webflux.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.Optional;

/**
 * Disposable PostgreSQL for the tests that need a real database.
 * <ol>
 *   <li>If {@code TEST_POSTGRES_URL} (an r2dbc URL) is set, as an env var or system property, that
 *       database is used, with {@code TEST_POSTGRES_USERNAME} / {@code TEST_POSTGRES_PASSWORD}.
 *       Point it at a throwaway database: the tests delete all rows.</li>
 *   <li>Otherwise, if Docker is available, a Testcontainers {@code postgres:16-alpine} is started once.</li>
 *   <li>Otherwise the database tests are skipped (reported as skipped, not as errors).</li>
 * </ol>
 */
public final class TestPostgres {

    public record Connection(String r2dbcUrl, String username, String password, String source) {
    }

    private static Optional<Connection> connection;

    private TestPostgres() {
    }

    public static synchronized Optional<Connection> connection() {
        if (connection == null) {
            connection = resolve();
        }
        return connection;
    }

    /** Call from a {@code @DynamicPropertySource} method. */
    public static void registerProperties(DynamicPropertyRegistry registry) {
        connection().ifPresent(c -> {
            registry.add("spring.r2dbc.url", c::r2dbcUrl);
            registry.add("spring.r2dbc.username", c::username);
            registry.add("spring.r2dbc.password", c::password);
        });
    }

    private static Optional<Connection> resolve() {
        String url = setting("TEST_POSTGRES_URL");
        if (url != null && !url.isBlank()) {
            return Optional.of(new Connection(url, orDefault(setting("TEST_POSTGRES_USERNAME"), "postgres"),
                    orDefault(setting("TEST_POSTGRES_PASSWORD"), ""), "TEST_POSTGRES_URL"));
        }
        if (!dockerAvailable()) {
            return Optional.empty();
        }
        PostgreSQLContainer<?> container = new PostgreSQLContainer<>("postgres:16-alpine");
        container.start();
        String r2dbcUrl = "r2dbc:postgresql://" + container.getHost() + ":"
                + container.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT) + "/" + container.getDatabaseName();
        return Optional.of(new Connection(r2dbcUrl, container.getUsername(), container.getPassword(), "testcontainers"));
    }

    private static boolean dockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable e) {
            return false;
        }
    }

    private static String setting(String key) {
        String value = System.getProperty(key);
        return value != null ? value : System.getenv(key);
    }

    private static String orDefault(String value, String fallback) {
        return value == null ? fallback : value;
    }
}
