package ec.com.prograwebs.facturacion;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

public abstract class PostgresTestSupport {
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6");
    static { POSTGRES.start(); }
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url",POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username",POSTGRES::getUsername);
        properties.add("spring.datasource.password",POSTGRES::getPassword);
        properties.add("app.bootstrap.enabled",() -> "false");
        properties.add("app.sri.network-enabled",() -> "false");
        properties.add("app.sri.production-enabled",() -> "false");
        properties.add("app.sri.worker-enabled",() -> "false");
        properties.add("app.cors.allowed-origins",() -> "http://localhost:5173");
    }
}
