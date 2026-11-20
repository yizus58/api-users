package com.nelumbo.webflux.infrastructure.config.initialization;

import com.nelumbo.webflux.infrastructure.exception.DatabaseInitializationException;
import io.r2dbc.spi.Connection;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.ConnectionFactoryOptions;
import io.r2dbc.spi.Option;
import org.slf4j.Logger;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Creates the PostgreSQL database named in {@code spring.r2dbc.url} if it does not exist yet, before the
 * context starts. Tables are created afterwards by {@code schema.sql} (spring.sql.init).
 * Disable with {@code app.database.create-if-missing=false} (the tests do).
 */
@Component
public class DatabaseCreationInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger logger = org.slf4j.LoggerFactory.getLogger(DatabaseCreationInitializer.class);

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        Environment env = applicationContext.getEnvironment();
        if (!env.getProperty("app.database.create-if-missing", Boolean.class, true)) {
            logger.info("app.database.create-if-missing=false: no se verifica la existencia de la base de datos.");
            return;
        }
        String r2dbcUrl = env.getProperty("spring.r2dbc.url", "r2dbc:postgresql://localhost:5332/webflux_db");
        String databaseUsername = env.getProperty("spring.r2dbc.username", "postgres");
        String databasePassword = env.getProperty("spring.r2dbc.password", "");

        String databaseName = extractDatabaseName(r2dbcUrl);
        String baseR2dbcUrl = r2dbcUrl.replaceAll("/[^/]+(?=\\?|$)", "/postgres");

        try {
            ConnectionFactoryOptions options = ConnectionFactoryOptions.parse(baseR2dbcUrl).mutate()
                    .option(Option.valueOf("user"), databaseUsername)
                    .option(Option.valueOf("password"), databasePassword)
                    .build();
            ConnectionFactory connectionFactory = ConnectionFactories.get(options);

            Mono.usingWhen(
                    connectionFactory.create(),
                    connection -> checkDatabaseExists(connection, databaseName)
                            .flatMap(exists -> {
                                if (Boolean.FALSE.equals(exists)) {
                                    return createDatabase(connection, databaseName);
                                }
                                logger.info("La base de datos '{}' ya existe.", databaseName);
                                return Mono.empty();
                            }),
                    Connection::close
            ).block(Duration.ofSeconds(30));
        } catch (Exception e) {
            throw new DatabaseInitializationException("Error al inicializar la base de datos con R2DBC", e);
        }
    }

    private String extractDatabaseName(String r2dbcUrl) {
        Pattern pattern = Pattern.compile("/[^/]+(?=\\?|$)");
        Matcher matcher = pattern.matcher(r2dbcUrl);
        if (matcher.find()) {
            return matcher.group().substring(1);
        }
        throw new IllegalArgumentException("No se pudo extraer el nombre de la base de datos de la URL R2DBC: " + r2dbcUrl);
    }

    private Mono<Boolean> checkDatabaseExists(Connection connection, String databaseName) {
        return Mono.from(connection.createStatement("SELECT 1 FROM pg_database WHERE datname = $1")
                        .bind("$1", databaseName)
                        .execute())
                .flatMapMany(result -> result.map((row, rowMetadata) -> row.get(0, Integer.class)))
                .hasElements();
    }

    private Mono<Void> createDatabase(Connection connection, String databaseName) {
        logger.info("Creando la base de datos '{}'...", databaseName);
        return Mono.from(connection.createStatement("CREATE DATABASE \"" + databaseName + "\"").execute())
                .flatMap(result -> Mono.from(result.getRowsUpdated()))
                .doOnSuccess(count -> logger.info("Base de datos '{}' creada exitosamente.", databaseName))
                .then();
    }
}
