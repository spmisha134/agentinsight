package com.agentinsight.taskcontext.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.taskcontext.model.DomainCandidate;
import com.agentinsight.taskcontext.model.TaskClassification;
import com.agentinsight.taskcontext.model.TaskType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TaskClassificationRepositoryTest {
    @TempDir
    Path tempDir;

    @Test
    void persistsTaskClassification() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        TaskClassificationRepository repository = new TaskClassificationRepository(properties(db));
        TaskClassification classification = new TaskClassification(
            "classification-1",
            "repo-a",
            "Add expiry tracking",
            TaskType.FEATURE,
            0.86,
            List.of(new DomainCandidate("inventory", 0.91, List.of("expiry"), List.of("src/main/java/inventory"))),
            List.of("add", "expiry", "track"),
            123
        );

        repository.save(classification);

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById("classification-1"))
            .get()
            .satisfies(saved -> {
                assertThat(saved.taskType()).isEqualTo(TaskType.FEATURE);
                assertThat(saved.domainCandidates()).extracting("name").containsExactly("inventory");
                assertThat(saved.extractedKeywords()).contains("expiry");
            });
    }

    private void createSchema(Path db) throws Exception {
        Files.createFile(db);
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db);
             var statement = connection.createStatement()) {
            for (String sql : Files.readString(Path.of("src/main/resources/db/migration/V4__task_classifications.sql")).split(";")) {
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
