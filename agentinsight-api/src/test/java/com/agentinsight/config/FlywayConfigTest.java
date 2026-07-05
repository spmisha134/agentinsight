package com.agentinsight.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FlywayConfigTest {
    @TempDir
    Path tempDir;

    @Test
    void migratesAgentInsightOwnedSqliteTables() throws Exception {
        Path database = tempDir.resolve("agentinsight.db");
        new FlywayConfig().flyway(new AgentInsightProperties(tempDir, tempDir, database));

        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + database);
             var statement = connection.createStatement();
             var resultSet = statement.executeQuery("""
                 SELECT name
                 FROM sqlite_master
                 WHERE type = 'table'
                   AND name = 'context_recommendation_cache'
                 """)) {
            assertThat(resultSet.next()).isTrue();
        }
    }
}
