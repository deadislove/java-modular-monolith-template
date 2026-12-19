package com.davidskyspace.modularmonolith.config.database;

import com.davidskyspace.modularmonolith.modules.user.UserEntity;
import com.davidskyspace.modularmonolith.modules.user.UserRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the "postgres" profile's DataSource factory (PostgresDataSourceConfig) actually
 * connects and persists against a real PostgreSQL instance. Requires a local Docker daemon.
 */
@Tag("integration")
@SpringBootTest
@ActiveProfiles("postgres")
@Testcontainers
class PostgresDataSourceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private UserRepository userRepository;

    @Test
    void persistsAndReadsUserFromRealPostgres() {
        UserEntity saved = userRepository.save(new UserEntity("pg-user", "pg-user@example.com"));

        assertThat(userRepository.findById(saved.getId())).isPresent();
        assertThat(userRepository.findByUsername("pg-user")).isPresent();
    }
}
