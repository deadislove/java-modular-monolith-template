package ${package}.config.database;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Database factory entry point: picks the active {@code spring.profiles.active}
 * (mysql / postgres / h2) and loads the matching DataSourceConfig below.
 */
@Configuration
@Import({MysqlDataSourceConfig.class, PostgresDataSourceConfig.class, H2DataSourceConfig.class})
public class DatabaseConfig {
}
