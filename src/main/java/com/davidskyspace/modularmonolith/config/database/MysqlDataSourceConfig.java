package com.davidskyspace.modularmonolith.config.database;

import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;

@Configuration
@Profile("mysql")
public class MysqlDataSourceConfig {

    @Bean
    public DataSource mysqlDataSource(DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().build();
    }
}
