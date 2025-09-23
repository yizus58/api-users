package com.nelumbo.webflux.config.initialization;

import com.nelumbo.webflux.exception.exceptions.DatabaseInitializationException;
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

@Component
public class DatabaseCreationInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger logger = org.slf4j.LoggerFactory.getLogger(DatabaseCreationInitializer.class);

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        Environment env = applicationContext.getEnvironment();
        String r2dbcUrl = env.getProperty("spring.r2dbc.url", "r2dbc:postgresql://localhost:5332/webflux_db");
        String databaseUsername = env.getProperty("spring.r2dbc.username", "postgres");
        String databasePassword = env.getProperty("spring.r2dbc.password", "root");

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
                                if ( Boolean.FALSE.equals(exists)) {
                                    return createDatabase(connection, databaseName);
                                } else {
                                    logger.info("La base de datos '{}' ya existe.", databaseName);
                                    return Mono.empty();
                                }
                            }),
                    Connection::close
            ).block(Duration.ofSeconds(30));

            ConnectionFactoryOptions tableCreationOptions = ConnectionFactoryOptions.parse(r2dbcUrl).mutate()
                    .option(Option.valueOf("user"), databaseUsername)
                    .option(Option.valueOf("password"), databasePassword)
                    .build();
            ConnectionFactory tableCreationConnectionFactory = ConnectionFactories.get(tableCreationOptions);

            Mono.usingWhen(
                    tableCreationConnectionFactory.create(),
                    connection -> dropMallCenterTableIfExists(connection)
                            .then(dropUserTableIfExists(connection))
                            .then(createUserTableIfNotExists(connection))
                            .then(createMallCenterTableIfNotExists(connection)),
                    Connection::close
            ).block(Duration.ofSeconds(30));

        } catch (Exception e) {
            throw new DatabaseInitializationException("Error al inicializar la base de datos o la tabla con R2DBC", e);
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
        return Mono.from(connection.createStatement("CREATE DATABASE \"" + databaseName + "\"")
                        .execute())
                .flatMap(result -> Mono.from(result.getRowsUpdated()))
                .doOnSuccess(count -> logger.info("Base de datos '{}' creada exitosamente.", databaseName))
                .then();
    }

    private Mono<Void> dropUserTableIfExists(Connection connection) {
        String query = "DROP TABLE IF EXISTS users";
        logger.info("Eliminando la tabla 'users' si existe...");
        return Mono.from(connection.createStatement(query).execute())
                .flatMap(result -> Mono.from(result.getRowsUpdated()))
                .doOnSuccess(count -> logger.info("Tabla 'users' eliminada exitosamente si existía."))
                .then();
    }

    private Mono<Void> dropMallCenterTableIfExists(Connection connection) {
        String query = "DROP TABLE IF EXISTS mall_centers";
        logger.info("Eliminando la tabla 'mall_centers' si existe...");
        return Mono.from(connection.createStatement(query).execute())
                .flatMap(result -> Mono.from(result.getRowsUpdated()))
                .doOnSuccess(count -> logger.info("Tabla 'mall_centers' eliminada exitosamente si existía."))
                .then();
    }

    private Mono<Void> createUserTableIfNotExists(Connection connection) {
        String query = "CREATE TABLE IF NOT EXISTS users (" +
                       "id VARCHAR(255) PRIMARY KEY, " +
                       "username VARCHAR(255) NOT NULL UNIQUE, " +
                       "password VARCHAR(255) NOT NULL, " +
                       "email VARCHAR(255) NOT NULL UNIQUE, " +
                       "role VARCHAR(255) NOT NULL, " +
                       "mall_center_id VARCHAR(255))";
        logger.info("Verificando/creando la tabla 'users'...");
        return Mono.from(connection.createStatement(query).execute())
                .flatMap(result -> Mono.from(result.getRowsUpdated()))
                .doOnSuccess(count -> logger.info("Tabla 'users' verificada/creada exitosamente."))
                .then();
    }

    private Mono<Void> createMallCenterTableIfNotExists(Connection connection) {
        String query = "CREATE TABLE IF NOT EXISTS mall_centers (" +
                       "id VARCHAR(255) PRIMARY KEY, " +
                       "name VARCHAR(255), " +
                       "address VARCHAR(255), " +
                       "capacity_locals BIGINT, " +
                       "user_id VARCHAR(255), " +
                       "FOREIGN KEY (user_id) REFERENCES users(id))";
        logger.info("Verificando/creando la tabla 'mall_centers'...");
        return Mono.from(connection.createStatement(query).execute())
                .flatMap(result -> Mono.from(result.getRowsUpdated()))
                .doOnSuccess(count -> logger.info("Tabla 'mall_centers' verificada/creada exitosamente."))
                .then();
    }
}
