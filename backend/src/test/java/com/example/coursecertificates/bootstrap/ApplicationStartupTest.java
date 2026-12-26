package com.example.coursecertificates.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

// 기동 시험은 업무용 SQL 마이그레이션 위치와 분리한다.
// Keep the startup test separate from the location of business SQL migrations.
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.flyway.locations=classpath:db/bootstrap"
)
@Import(ApplicationStartupTest.BootstrapMigrationConfiguration.class)
@Testcontainers
class ApplicationStartupTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7");

    @LocalServerPort
    private int port;

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void startsWebServerAndAppliesTestMigration() {
        var migration = flyway.info().current();

        assertThat(port).isPositive();
        assertThat(migration).isNotNull();
        assertThat(migration.getVersion().getVersion()).isEqualTo("1");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM bootstrap_probe", Long.class)).isZero();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class BootstrapMigrationConfiguration {

        @Bean
        JavaMigration bootstrapProbeMigration() {
            return new V1__BootstrapProbe();
        }
    }

    private static final class V1__BootstrapProbe extends BaseJavaMigration {

        @Override
        public void migrate(Context context) throws SQLException {
            try (var statement = context.getConnection().createStatement()) {
                statement.execute("CREATE TABLE bootstrap_probe (id integer PRIMARY KEY)");
            }
        }
    }
}
