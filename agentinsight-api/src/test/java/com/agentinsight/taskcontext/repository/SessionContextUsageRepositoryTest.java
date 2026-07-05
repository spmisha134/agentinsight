package com.agentinsight.taskcontext.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.taskcontext.model.FileInteraction;
import com.agentinsight.taskcontext.model.FileInteractionAction;
import com.agentinsight.taskcontext.model.SessionContextUsage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SessionContextUsageRepositoryTest {
    @TempDir
    Path tempDir;

    @Test
    void upsertsBySessionIdWithoutDuplicatingRecords() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        SessionContextUsageRepository repository = new SessionContextUsageRepository(properties(db));

        repository.save(usage("id-1", "session-1", "repo-a", 100));
        repository.save(usage("id-2", "session-1", "repo-a", 200));

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findBySessionId("session-1"))
            .get()
            .satisfies(saved -> {
                assertThat(saved.totalInputTokens()).isEqualTo(200);
                assertThat(saved.filesRead()).extracting("path").contains("src/main/java/App.java");
            });
    }

    private SessionContextUsage usage(String id, String sessionId, String repositoryId, long inputTokens) {
        return new SessionContextUsage(
            id,
            sessionId,
            repositoryId,
            "CODEX",
            "gpt-5",
            "unknown",
            "Add a feature",
            List.of("add", "feature"),
            List.of(new FileInteraction("src/main/java/App.java", FileInteractionAction.READ, 1, 1L, 1L, null)),
            List.of(),
            List.of(),
            List.of("sed -n 1,120p src/main/java/App.java"),
            inputTokens,
            50,
            25,
            BigDecimal.valueOf(0.01),
            "unknown",
            1,
            2,
            3,
            4
        );
    }

    private void createSchema(Path db) throws Exception {
        Files.createFile(db);
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db);
             var statement = connection.createStatement()) {
            for (String sql : Files.readString(Path.of("src/main/resources/db/migration/V3__task_context_usage.sql")).split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        }
    }

    private AgentInsightProperties properties(Path db) {
        return new AgentInsightProperties(tempDir.resolve("codex"), tempDir.resolve("data"), db);
    }
}
