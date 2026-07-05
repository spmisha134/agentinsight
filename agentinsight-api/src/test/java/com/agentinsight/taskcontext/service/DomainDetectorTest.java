package com.agentinsight.taskcontext.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.taskcontext.model.FileInteraction;
import com.agentinsight.taskcontext.model.FileInteractionAction;
import com.agentinsight.taskcontext.model.SessionContextUsage;
import com.agentinsight.taskcontext.repository.SessionContextUsageRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DomainDetectorTest {
    @TempDir
    Path tempDir;

    @Test
    void detectsDomainsFromConfiguredHintsAndHistoricalPaths() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        SessionContextUsageRepository repository = new SessionContextUsageRepository(properties(db));
        repository.save(usage("session-1", "repo-a", "src/main/java/com/app/inventory/FreezerItemService.java"));
        repository.save(usage("session-2", "repo-a", "src/main/java/com/app/loyalty/PointsService.java"));
        DomainDetector detector = new DomainDetector(repository);

        var candidates = detector.detect("repo-a", List.of("expiry", "freezer", "points"));

        assertThat(candidates).hasSizeGreaterThanOrEqualTo(2);
        assertThat(candidates).extracting("name").contains("inventory", "loyalty");
        assertThat(candidates.getFirst().confidence()).isGreaterThan(0.5);
    }

    @Test
    void detectsDomainFromRepositoryContextRules() throws Exception {
        Path repositoryRoot = tempDir.resolve("repo");
        Files.createDirectories(repositoryRoot.resolve(".agentinsight"));
        Files.writeString(repositoryRoot.resolve(".agentinsight/context-rules.yml"), """
            domainHints:
              billing:
                keywords: [invoice, payment]
                paths:
                  - src/main/java/billing/**
            """);
        DomainDetector detector = new DomainDetector(new SessionContextUsageRepository(properties(tempDir.resolve("empty.sqlite"))));

        var candidates = detector.detect(repositoryRoot.toString(), List.of("invoice"));

        assertThat(candidates).extracting("name").contains("billing");
        assertThat(candidates.getFirst().matchedKeywords()).contains("invoice");
    }

    private SessionContextUsage usage(String sessionId, String repositoryId, String modifiedPath) {
        return new SessionContextUsage(
            sessionId,
            sessionId,
            repositoryId,
            "CODEX",
            "gpt-5",
            "feature",
            "Add expiry tracking",
            List.of("expiry", "tracking"),
            List.of(),
            List.of(new FileInteraction(modifiedPath, FileInteractionAction.MODIFY, 1, 1L, 2L, null)),
            List.of(),
            List.of(),
            0,
            0,
            0,
            null,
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
