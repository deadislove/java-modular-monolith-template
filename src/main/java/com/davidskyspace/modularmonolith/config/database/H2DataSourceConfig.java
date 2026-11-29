package com.davidskyspace.modularmonolith.config.database;

import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;

/**
 * Dev-default profile: embedded H2, no external service required.
 */
@Configuration
@Profile("h2")
public class H2DataSourceConfig {

    @Bean
    public DataSource h2DataSource(DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().build();
    }
}
