package com.agentinsight.taskcontext.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.taskcontext.model.TaskType;
import com.agentinsight.taskcontext.repository.SessionContextUsageRepository;
import com.agentinsight.taskcontext.repository.TaskClassificationRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TaskClassificationServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void classifiesAndPersistsLocally() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        AgentInsightProperties properties = new AgentInsightProperties(tempDir.resolve("codex"), tempDir.resolve("data"), db);
        TaskClassificationRepository repository = new TaskClassificationRepository(properties);
        TaskClassificationService service = new TaskClassificationService(
            new KeywordExtractor(),
            new TaskClassifier(),
            new DomainDetector(new SessionContextUsageRepository(properties)),
            repository
        );

        var classification = service.classifyAndSave("repo-a", "Add expiry tracking to SmartFreezer");

        assertThat(classification.taskType()).isEqualTo(TaskType.FEATURE);
        assertThat(classification.domainCandidates()).extracting("name").contains("inventory");
        assertThat(repository.count()).isEqualTo(1);
    }

    private void createSchema(Path db) throws Exception {
        Files.createFile(db);
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db);
             var statement = connection.createStatement()) {
            for (String migration : List.of("V3__task_context_usage.sql", "V4__task_classifications.sql")) {
                for (String sql : Files.readString(Path.of("src/main/resources/db/migration/" + migration)).split(";")) {
                    if (!sql.isBlank()) {
                        statement.execute(sql);
                    }
                }
            }
        }
    }
}
