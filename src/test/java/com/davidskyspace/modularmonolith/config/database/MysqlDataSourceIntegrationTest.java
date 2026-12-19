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
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the "mysql" profile's DataSource factory (MysqlDataSourceConfig) actually
 * connects and persists against a real MySQL instance. Requires a local Docker daemon.
 */
@Tag("integration")
@SpringBootTest
@ActiveProfiles("mysql")
@Testcontainers
class MysqlDataSourceIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0.36");

    @DynamicPropertySource
    static void mysqlProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    private UserRepository userRepository;

    @Test
    void persistsAndReadsUserFromRealMysql() {
        UserEntity saved = userRepository.save(new UserEntity("mysql-user", "mysql-user@example.com"));

        assertThat(userRepository.findById(saved.getId())).isPresent();
        assertThat(userRepository.findByUsername("mysql-user")).isPresent();
    }
}
