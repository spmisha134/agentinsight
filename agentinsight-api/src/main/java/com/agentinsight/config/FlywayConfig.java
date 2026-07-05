package com.agentinsight.config;

import java.nio.file.Files;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FlywayConfig {
    @Bean
    public Flyway flyway(AgentInsightProperties properties) {
        try {
            if (properties.databasePath() != null && properties.databasePath().getParent() != null) {
                Files.createDirectories(properties.databasePath().getParent());
            }
            Flyway flyway = Flyway.configure()
                .dataSource("jdbc:sqlite:" + properties.databasePath(), null, null)
                .locations("classpath:db/migration")
                .load();
            flyway.migrate();
            return flyway;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize AgentInsight database migrations", e);
        }
    }
}

