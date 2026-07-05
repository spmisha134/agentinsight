package com.agentinsight.taskcontext.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.cost.model.Pricing;
import com.agentinsight.cost.service.CostCalculator;
import com.agentinsight.cost.service.PricingProperties;
import com.agentinsight.cost.service.PricingService;
import com.agentinsight.source.sqlite.CodexStateRepository;
import com.agentinsight.taskcontext.repository.SessionContextUsageRepository;
import com.agentinsight.taskcontext.repository.TaskClassificationRepository;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SessionContextIndexerTest {
    @TempDir
    Path tempDir;

    @Test
    void indexesIncrementallyAndUsesMissingRepositoryFallback() throws Exception {
        Path db = tempDir.resolve("agentinsight.sqlite");
        createSchema(db);
        Path rollout = tempDir.resolve("rollout.jsonl");
        Files.writeString(rollout, """
            {"type":"message","payload":{"role":"user","content":"Fix inventory expiry bug"}}
            {"type":"tool_call","payload":{"tool_name":"read","arguments":{"path":"src/main/java/inventory/ExpiryService.java"}}}
            {"payload":{"info":{"total_token_usage":{"input_tokens":1000000,"cached_input_tokens":250000,"output_tokens":100000,"total_tokens":1100000}}}}
            """);
        AgentInsightProperties properties = new AgentInsightProperties(tempDir.resolve("codex"), tempDir.resolve("data"), db);
        SessionContextUsageRepository usageRepository = new SessionContextUsageRepository(properties);
        TaskClassificationService classificationService = new TaskClassificationService(
            new KeywordExtractor(),
            new TaskClassifier(),
            new DomainDetector(usageRepository),
            new TaskClassificationRepository(properties)
        );
        CodexStateRepository.RawThread thread = new CodexStateRepository.RawThread(
            "session-1",
            rollout.toString(),
            null,
            "Fix inventory expiry bug",
            null,
            "main",
            "gpt-5",
            1,
            2,
            0
        );
        SessionContextIndexer indexer = new SessionContextIndexer(
            new FakeCodexStateRepository(properties, List.of(thread)),
            usageRepository,
            new RolloutContextExtractor(),
            new RepositoryResolver(),
            new CostCalculator(),
            new PricingService(new PricingProperties(Map.of("gpt-5", new Pricing(BigDecimal.ONE, BigDecimal.valueOf(0.5), BigDecimal.TEN)))),
            classificationService
        );

        var firstRun = indexer.indexIncremental();
        var secondRun = indexer.indexIncremental();

        assertThat(firstRun.indexedSessions()).isEqualTo(1);
        assertThat(secondRun.skippedSessions()).isEqualTo(1);
        assertThat(usageRepository.count()).isEqualTo(1);
        assertThat(usageRepository.findBySessionId("session-1"))
            .get()
            .satisfies(usage -> {
                assertThat(usage.repositoryId()).isEqualTo(RepositoryResolver.UNKNOWN_REPOSITORY);
                assertThat(usage.taskType()).isEqualTo("bug_fix");
                assertThat(usage.filesRead()).extracting("path").contains("src/main/java/inventory/ExpiryService.java");
                assertThat(usage.totalInputTokens()).isEqualTo(1_000_000);
                assertThat(usage.cachedTokens()).isEqualTo(250_000);
                assertThat(usage.totalOutputTokens()).isEqualTo(100_000);
                assertThat(usage.estimatedCost()).isEqualByComparingTo("1.875000");
            });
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

    private static class FakeCodexStateRepository extends CodexStateRepository {
        private final List<RawThread> threads;

        FakeCodexStateRepository(AgentInsightProperties properties, List<RawThread> threads) {
            super(properties);
            this.threads = threads;
        }

        @Override
        public List<RawThread> findThreads() {
            return threads;
        }
    }
}
